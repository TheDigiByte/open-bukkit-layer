// SPDX-License-Identifier: GPL-3.0-only
package org.openbukkit;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import java.util.UUID;
import org.openbukkit.abi.SoulCore;
import org.openbukkit.abi.SoulPlayers;
import org.openbukkit.jvm.Native;

/**
 * The properties of a player's profile from the server's own record: an online player's profile
 * ({@code players.profile_properties}: what the session server or the proxy gave, its skin in
 * {@code textures}) and the user cache ({@code players.lookup_profile} with
 * {@code profile_flag.CACHED}). Both work from the calling thread, the server's own included.
 */
final class VProfiles {
    private VProfiles() {}

    private static final UUID NIL = new UUID(0, 0);
    /** {@code profile_flag::CACHED}: only what the server knows, allowed on every thread. */
    private static final int CACHED = 2;

    /** Whether the server has {@code players.profile_properties} (host minor 11). */
    private static boolean properties() {
        return SoulPlayers.available() && SoulPlayers.hostMinor() >= 11;
    }

    /** Whether the server has {@code players.lookup_profile} (host minor 21). */
    private static boolean lookup() {
        return SoulPlayers.available() && SoulPlayers.hostMinor() >= 21;
    }

    /** Whether a profile carries the skin's property ({@code textures}). */
    static boolean hasTextures(PlayerProfile profile) {
        if (profile == null) {
            return false;
        }
        for (ProfileProperty p : profile.getProperties()) {
            if ("textures".equals(p.getName())) {
                return true;
            }
        }
        return false;
    }

    /**
     * A profile with the server's record of the player added to it: the online player's
     * properties ({@code profile_properties}), else the cached entry of the user cache
     * ({@code lookup_profile} with {@code CACHED}). The id wins over the name. Never asks the
     * services, so it works on every thread.
     */
    static PlayerProfile fill(PlayerProfile profile, UUID id, String name) {
        if (profile == null) {
            return null;
        }
        if (properties() && id != null) {
            String json = VScoreboard.read((s, buf) -> SoulPlayers.profile_properties(Native.plugin, s.uuid(id), buf));
            if (json != null && !json.isEmpty()) {
                addProperties(profile, json);
                return profile;
            }
        }
        if (lookup()) {
            lookupInto(profile, id, name, CACHED);
        }
        return profile;
    }

    /**
     * A profile completed from the services (online mode: name, UUID and properties with the
     * skin). Only from a thread that may wait for them; on the server's thread it does nothing.
     */
    static PlayerProfile complete(PlayerProfile profile, UUID id, String name) {
        if (profile == null || !lookup() || !Ctx.offMain()) {
            return profile;
        }
        lookupInto(profile, id, name, 0);
        return profile;
    }

    /** The properties of a session server JSON array, added to the profile (empty or malformed: none). */
    private static void addProperties(PlayerProfile profile, String json) {
        if (json != null && !json.isEmpty()) {
            VProfile.readProperties(profile, json);
        }
    }

    private static void lookupInto(PlayerProfile profile, UUID id, String name, int flags) {
        UUID byId = id == null ? NIL : id;
        String byName = name == null ? "" : name;
        if (byId.equals(NIL) && byName.isEmpty()) {
            return;
        }
        String json;
        try {
            json = VScoreboard.read(
                    (s, buf) -> SoulPlayers.lookup_profile(Native.plugin, s.str(byName), s.uuid(byId), flags, buf));
        } catch (RuntimeException e) {
            return; // the server has no such call, or refuses it on this thread
        }
        if (json == null || json.isEmpty()) {
            return;
        }
        try {
            com.google.gson.JsonObject o = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
            if (profile.getId() == null
                    && o.get("id") instanceof com.google.gson.JsonPrimitive p
                    && !p.isJsonNull()) {
                profile.setId(UUID.fromString(p.getAsString()));
            }
            if (profile.getName() == null
                    && o.get("name") instanceof com.google.gson.JsonPrimitive p
                    && !p.isJsonNull()) {
                profile.setName(p.getAsString());
            }
            if (o.get("properties") instanceof com.google.gson.JsonArray props) {
                addProperties(profile, props.toString());
            }
        } catch (RuntimeException e) {
            Native.log(SoulCore.LOG_LEVEL_WARN, "Unreadable profile answer: " + e);
        }
    }
}
