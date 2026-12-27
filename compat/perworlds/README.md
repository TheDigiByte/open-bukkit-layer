# PerWorlds adapter

Lets [PerWorlds](https://hangar.papermc.io/TheNextLvl/PerWorlds) save and load the player data of each
group of worlds on the Open Bukkit Layer. On Paper, PerWorlds reads Paper's configuration
(`GlobalConfiguration`) and changes Mojang's player directly; this adapter provides its own class of
that name (`SimpleVersionHandler` of PerWorlds' 26.4 internals), which does the same through the
Bukkit API. Only PerWorlds sees it: `GlobalConfiguration` stays missing for every plugin.

Advancements stay with the player and are the same in every group: PerWorlds writes them to its files,
but does not take them back from there. Paper sets the progress without the advancements' rewards; the
Bukkit API gives the rewards again, so each change of the group would hand out items and experience.

## Licence

GPL-3.0-only, like the Open Bukkit Layer it extends. It is the Open Bukkit Layer's own code written
against the replaced class's members: it contains no code of PerWorlds.
