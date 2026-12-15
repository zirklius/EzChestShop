package me.deadlight.ezchestshop.utils;

import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import com.google.common.collect.Sets;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Range;

@ApiStatus.Internal
public final class VersionUtil {
    private VersionUtil() {}

    public enum MinecraftVersion {
        v26_4(5136, "26.4", "me.deadlight.ezchestshop.internal.v26_4.NmsHandleImpl"),
        v26_3(5023, "26.3", "me.deadlight.ezchestshop.internal.v26_3.NmsHandleImpl"),
        v26_2(4903, "26.2", "me.deadlight.ezchestshop.internal.v26_2.NmsHandleImpl");

        private static final Int2ObjectMap<MinecraftVersion> SUPPORTED_VERSIONS = new Int2ObjectOpenHashMap<>();

        static {
            for (MinecraftVersion version : MinecraftVersion.values()) {
                SUPPORTED_VERSIONS.put(version.getDataVersion(), version);
            }
        }

        private final int dataVersion;
        private final String version;
        private final String handle;

        MinecraftVersion(@Range(from = 0, to = Integer.MAX_VALUE) int dataVersion,
                         @NotNull String version,
                         @NotNull String handle) {
            this.dataVersion = dataVersion;
            this.version = Objects.requireNonNull(version);
            this.handle = Objects.requireNonNull(handle);
        }

        public final @Range(from = 0, to = Integer.MAX_VALUE) int getDataVersion() {
            return dataVersion;
        }

        public final @NotNull String getVersion() {
            return version;
        }

        public final @NotNull String getHandle() {
            return handle;
        }

        @Override
        public final String toString() {
            return version;
        }
    }

    public static Collection<MinecraftVersion> getSupportedVersions() {
        return Sets.newHashSet(MinecraftVersion.SUPPORTED_VERSIONS.values());
    }

    public static Optional<MinecraftVersion> getMinecraftVersion() {
        OptionalInt dataVersion = getDataVersion();
        if (dataVersion.isPresent()) {
            return Optional.ofNullable(MinecraftVersion.SUPPORTED_VERSIONS.get(dataVersion.getAsInt()));
        } else {
            return Optional.empty();
        }
    }

    /**
     * @see <a href="https://minecraft.wiki/w/Data_version#List_of_data_versions">Data version - Minecraft Wiki</a>
     */
    @SuppressWarnings("deprecation")
    public static OptionalInt getDataVersion() {
        // UnsafeValues is not considered public API.
        // It is therefore not safe to assume this call signature will exist.
        try {
            return OptionalInt.of(Bukkit.getUnsafe().getDataVersion());
        } catch (Throwable t) {
            return OptionalInt.empty();
        }
    }

}
