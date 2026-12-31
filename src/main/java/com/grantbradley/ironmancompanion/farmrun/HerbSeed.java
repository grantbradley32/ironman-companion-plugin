package com.grantbradley.ironmancompanion.farmrun;

/** The seed to plant in every herb patch. */
public enum HerbSeed
{
	GUAM("Guam seed"),
	MARRENTILL("Marrentill seed"),
	TARROMIN("Tarromin seed"),
	HARRALANDER("Harralander seed"),
	RANARR("Ranarr seed"),
	TOADFLAX("Toadflax seed"),
	IRIT("Irit seed"),
	AVANTOE("Avantoe seed"),
	KWUARM("Kwuarm seed"),
	HUASCA("Huasca seed"),
	SNAPDRAGON("Snapdragon seed"),
	CADANTINE("Cadantine seed"),
	LANTADYME("Lantadyme seed"),
	DWARF_WEED("Dwarf weed seed"),
	TORSTOL("Torstol seed");

	final String itemName;

	HerbSeed(String itemName)
	{
		this.itemName = itemName;
	}

	@Override
	public String toString()
	{
		return itemName.replace(" seed", "");
	}
}
