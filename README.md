# IronOS

RuneLite plugin for the **IronOS** phone app. It keeps your account
in your pocket and lets you share milestones with friends.

## What it syncs to the app

- **Bank**: every item, tab and placeholder, plus your potion storage, worn
  items, inventory and skill levels. Taken when you open your bank.
- **Farm runs**: herb, tree, fruit tree and other patches, and bird houses,
  read from what RuneLite's Time Tracking plugin saves. Keep Time Tracking on.
- **Kingdom of Miscellania**: approval and coffer, so the app can estimate them
  between visits.

## Sharing with friends

When **Share with friends** is on, the plugin posts these to friends you've
added in the app (and sends them a phone notification):

- Level-ups (from the level you choose, 50 by default)
- New collection log slots (turn on the in-game *Collection log - New addition
  notification* setting)
- Pets, quests and combat achievement tasks
- Drops worth at least the amount you choose (1M by default)

## Setup

1. Install the IronOS phone app and create an account.
2. In the IronOS plugin settings, enter the same email and password and turn on
   **Sync to phone**.
3. Open your bank once.

## Privacy

**Network notice:** this plugin submits your IP address to 3rd-party servers
(Google Firebase, and Expo's push notification service when you share events)
that are not controlled or verified by the RuneLite developers. It only does so
after you turn on **Sync to phone** and enter your app login.

Data is sent to the app's Firebase project and stored under your account.
Only you can read your bank and timers. Shared events can be read only by
people on your friends list in the app. Your password is stored only in your
RuneLite settings on this computer.

The plugin only reads game state. It never clicks, moves or plays for you.
