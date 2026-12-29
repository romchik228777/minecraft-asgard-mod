package com.romchik228777.asgard;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class SecretLocationData extends SavedData {
    private static final String KEY = AsgardMod.MOD_ID + "_secret_location";
    private boolean built;
    private boolean flaskSpawned;

    public SecretLocationData() {
    }

    public SecretLocationData(CompoundTag tag) {
        this.built = tag.getBoolean("built");
        this.flaskSpawned = tag.getBoolean("flaskSpawned");
    }

    public static SecretLocationData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(SecretLocationData::new, SecretLocationData::new, KEY);
    }

    public boolean isBuilt() {
        return built;
    }

    public void setBuilt(boolean built) {
        this.built = built;
        setDirty();
    }

    public boolean isFlaskSpawned() {
        return flaskSpawned;
    }

    public void setFlaskSpawned(boolean flaskSpawned) {
        this.flaskSpawned = flaskSpawned;
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("built", built);
        tag.putBoolean("flaskSpawned", flaskSpawned);
        return tag;
    }
}
