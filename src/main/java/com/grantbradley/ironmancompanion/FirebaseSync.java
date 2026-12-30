package com.grantbradley.ironmancompanion;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;
import okhttp3.FormBody;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Signs in to Firebase as you and writes documents to Firestore
 * using Firebase's plain web (REST) APIs, so no extra libraries are needed.
 *
 * Data is stored at users/{your uid}/snapshots/{name}. The security rules
 * only let that signed-in user read or write it.
 */
@Slf4j
class FirebaseSync
{
	// These identify the Firebase project. They are not secrets:
	// your login and the security rules are what protect the data.
	private static final String API_KEY = "AIzaSyBAHRqEB43AmjrKrYyVrGL-X4VTJOBKPbw";
	private static final String PROJECT_ID = "ironmanosrs";

	private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

	private final OkHttpClient http;
	private final Gson gson;
	private final Consumer<String> chat;

	private String idToken;
	private String refreshToken;
	private String uid;
	private long tokenExpiresAtMillis;
	private String signedInEmail;
	private boolean announcedConnected = false;
	private boolean announcedError = false;

	// Sent with every request so the servers can tell where it came from
	static final String USER_AGENT = "IronOS RuneLite plugin (https://github.com/grantbradley32/ironman-companion-plugin)";

	FirebaseSync(OkHttpClient http, Gson gson, Consumer<String> chat)
	{
		this.http = http.newBuilder()
			.addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
				.header("User-Agent", USER_AGENT)
				.build()))
			.build();
		this.gson = gson;
		this.chat = chat;
	}

	/** Upload one document. Call this off the game thread. */
	synchronized void upload(String email, String password, String docName, Map<String, Object> data)
	{
		try
		{
			ensureSignedIn(email, password);

			Map<String, Object> body = new LinkedHashMap<>();
			body.put("fields", toFields(data));

			String url = "https://firestore.googleapis.com/v1/projects/" + PROJECT_ID
				+ "/databases/(default)/documents/users/" + uid + "/snapshots/" + docName;
			Request request = new Request.Builder()
				.url(url)
				.header("Authorization", "Bearer " + idToken)
				.patch(RequestBody.create(JSON, gson.toJson(body)))
				.build();

			try (Response response = http.newCall(request).execute())
			{
				if (!response.isSuccessful())
				{
					throw new IOException("Firestore said " + response.code() + ": " + response.body().string());
				}
			}

			log.info("Uploaded {} to Firebase", docName);
			announcedError = false;
			if (!announcedConnected)
			{
				announcedConnected = true;
				chat.accept("Connected to Firebase. Your " + docName + " data is synced.");
			}
		}
		catch (Exception e)
		{
			log.warn("Firebase upload of {} failed", docName, e);
			if (!announcedError)
			{
				announcedError = true;
				chat.accept("Firebase sync failed: " + e.getMessage());
			}
		}
	}

	/**
	 * Add one event (a level-up, a drop...) to feeds/{uid}/events, where
	 * the friends you've added in the phone app can read it.
	 */
	synchronized void addEvent(String email, String password, Map<String, Object> event)
	{
		try
		{
			ensureSignedIn(email, password);
			Map<String, Object> body = new LinkedHashMap<>();
			body.put("fields", toFields(event));
			String url = "https://firestore.googleapis.com/v1/projects/" + PROJECT_ID
				+ "/databases/(default)/documents/feeds/" + uid + "/events";
			Request request = new Request.Builder()
				.url(url)
				.header("Authorization", "Bearer " + idToken)
				.post(RequestBody.create(JSON, gson.toJson(body)))
				.build();
			try (Response response = http.newCall(request).execute())
			{
				if (!response.isSuccessful())
				{
					throw new IOException("Firestore said " + response.code() + ": " + response.body().string());
				}
			}
			log.info("Shared event: {}", event.get("title"));
			notifyFriends(event);
		}
		catch (Exception e)
		{
			log.warn("Sharing an event failed", e);
		}
	}

	/**
	 * Send a phone notification to each friend you've added who has also
	 * added you. Firestore only lets you read the push address of someone
	 * whose friends list includes you, so others are skipped.
	 */
	private void notifyFriends(Map<String, Object> event) throws IOException
	{
		JsonObject profile = getDoc("profiles/" + uid);
		if (profile == null || !profile.has("fields") || !profile.getAsJsonObject("fields").has("friends"))
		{
			return;
		}
		JsonObject friendsValue = profile.getAsJsonObject("fields").getAsJsonObject("friends").getAsJsonObject("arrayValue");
		if (friendsValue == null || !friendsValue.has("values"))
		{
			return;
		}

		List<Map<String, Object>> messages = new ArrayList<>();
		for (com.google.gson.JsonElement friend : friendsValue.getAsJsonArray("values"))
		{
			String friendUid = friend.getAsJsonObject().get("stringValue").getAsString();
			JsonObject tokenDoc = getDoc("pushTokens/" + friendUid);
			if (tokenDoc == null || !tokenDoc.has("fields"))
			{
				continue;
			}
			String token = tokenDoc.getAsJsonObject("fields").getAsJsonObject("token").get("stringValue").getAsString();
			Map<String, Object> message = new LinkedHashMap<>();
			message.put("to", token);
			message.put("title", event.get("rsn") != null ? event.get("rsn") : "Your friend");
			message.put("body", event.get("title"));
			message.put("sound", "default");
			messages.add(message);
		}
		if (messages.isEmpty())
		{
			return;
		}

		Request request = new Request.Builder()
			.url("https://exp.host/--/api/v2/push/send")
			.header("Accept", "application/json")
			.post(RequestBody.create(JSON, gson.toJson(messages)))
			.build();
		try (Response response = http.newCall(request).execute())
		{
			log.info("Notified {} friend(s): {}", messages.size(), response.code());
		}
	}

	/** Read one Firestore document, or null if it's missing or not allowed. */
	private JsonObject getDoc(String path) throws IOException
	{
		Request request = new Request.Builder()
			.url("https://firestore.googleapis.com/v1/projects/" + PROJECT_ID + "/databases/(default)/documents/" + path)
			.header("Authorization", "Bearer " + idToken)
			.get()
			.build();
		try (Response response = http.newCall(request).execute())
		{
			if (!response.isSuccessful())
			{
				return null;
			}
			return gson.fromJson(response.body().string(), JsonObject.class);
		}
	}

	private void ensureSignedIn(String email, String password) throws IOException
	{
		if (email == null || email.isEmpty() || password == null || password.isEmpty())
		{
			throw new IOException("enter your Firebase email and password in the plugin settings");
		}

		boolean sameUser = email.equals(signedInEmail);
		long now = System.currentTimeMillis();

		if (sameUser && idToken != null && now < tokenExpiresAtMillis - 60_000)
		{
			return;
		}

		if (sameUser && refreshToken != null)
		{
			try
			{
				refresh();
				return;
			}
			catch (IOException e)
			{
				log.info("Token refresh failed, signing in again", e);
			}
		}

		signIn(email, password);
	}

	private void signIn(String email, String password) throws IOException
	{
		JsonObject payload = new JsonObject();
		payload.addProperty("email", email);
		payload.addProperty("password", password);
		payload.addProperty("returnSecureToken", true);

		Request request = new Request.Builder()
			.url("https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=" + API_KEY)
			.post(RequestBody.create(JSON, gson.toJson(payload)))
			.build();

		JsonObject result = call(request, "sign-in");
		idToken = result.get("idToken").getAsString();
		refreshToken = result.get("refreshToken").getAsString();
		uid = result.get("localId").getAsString();
		tokenExpiresAtMillis = System.currentTimeMillis() + Long.parseLong(result.get("expiresIn").getAsString()) * 1000;
		signedInEmail = email;
	}

	private void refresh() throws IOException
	{
		Request request = new Request.Builder()
			.url("https://securetoken.googleapis.com/v1/token?key=" + API_KEY)
			.post(new FormBody.Builder()
				.add("grant_type", "refresh_token")
				.add("refresh_token", refreshToken)
				.build())
			.build();

		JsonObject result = call(request, "token refresh");
		idToken = result.get("id_token").getAsString();
		refreshToken = result.get("refresh_token").getAsString();
		uid = result.get("user_id").getAsString();
		tokenExpiresAtMillis = System.currentTimeMillis() + Long.parseLong(result.get("expires_in").getAsString()) * 1000;
	}

	private JsonObject call(Request request, String what) throws IOException
	{
		try (Response response = http.newCall(request).execute())
		{
			String text = response.body().string();
			if (!response.isSuccessful())
			{
				String reason = text;
				try
				{
					reason = gson.fromJson(text, JsonObject.class)
						.getAsJsonObject("error").get("message").getAsString();
				}
				catch (Exception ignored)
				{
				}
				throw new IOException(what + " failed (" + reason + ")");
			}
			return gson.fromJson(text, JsonObject.class);
		}
	}

	// ---- Convert plain Java maps and lists into Firestore's typed JSON ----

	private Map<String, Object> toFields(Map<String, Object> data)
	{
		Map<String, Object> fields = new LinkedHashMap<>();
		for (Map.Entry<String, Object> entry : data.entrySet())
		{
			if (entry.getValue() == null)
			{
				continue;
			}
			fields.put(entry.getKey(), toValue(entry.getValue()));
		}
		return fields;
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> toValue(Object value)
	{
		Map<String, Object> v = new LinkedHashMap<>();
		if (value instanceof Boolean)
		{
			v.put("booleanValue", value);
		}
		else if (value instanceof Integer || value instanceof Long)
		{
			v.put("integerValue", value.toString());
		}
		else if (value instanceof Number)
		{
			v.put("doubleValue", ((Number) value).doubleValue());
		}
		else if (value instanceof Map)
		{
			Map<String, Object> inner = new LinkedHashMap<>();
			inner.put("fields", toFields((Map<String, Object>) value));
			v.put("mapValue", inner);
		}
		else if (value instanceof List)
		{
			List<Object> values = new ArrayList<>();
			for (Object item : (List<Object>) value)
			{
				values.add(toValue(item));
			}
			Map<String, Object> inner = new LinkedHashMap<>();
			inner.put("values", values);
			v.put("arrayValue", inner);
		}
		else
		{
			v.put("stringValue", value.toString());
		}
		return v;
	}
}
