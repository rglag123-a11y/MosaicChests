package pl.mosaicchests;
record PackItem(String id,String model){PackItem{WorldContent.validId(id);if(model==null||!model.matches("[a-z0-9_]+:[a-z0-9_/-]+"))throw new IllegalArgumentException(Messages.get("chests.invalid-assets",model));}}
