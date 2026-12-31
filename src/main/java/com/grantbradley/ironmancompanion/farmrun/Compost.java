package com.grantbradley.ironmancompanion.farmrun;

/** What to put on each patch after planting. */
public enum Compost
{
	BOTTOMLESS("Bottomless bucket"),
	ULTRACOMPOST("Ultracompost"),
	SUPERCOMPOST("Supercompost"),
	COMPOST("Compost"),
	NONE("None");

	private final String label;

	Compost(String label)
	{
		this.label = label;
	}

	ItemReq req(int patches)
	{
		switch (this)
		{
			case BOTTOMLESS:
				return ItemReq.of("Bottomless compost bucket", 1, "Bottomless compost bucket");
			case ULTRACOMPOST:
				return ItemReq.supply("Ultracompost", patches, "Ultracompost");
			case SUPERCOMPOST:
				return ItemReq.supply("Supercompost", patches, "Supercompost");
			case COMPOST:
				return ItemReq.supply("Compost", patches, "Compost");
			default:
				return null;
		}
	}

	@Override
	public String toString()
	{
		return label;
	}
}
