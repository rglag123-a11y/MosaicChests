package pl.mosaicchests;
final class WorldContent {static void validId(String id){if(id==null||!id.matches("[a-z0-9_]+:[a-z0-9_]+"))throw new IllegalArgumentException(Messages.get("lucky.invalid-definition",id));}}
