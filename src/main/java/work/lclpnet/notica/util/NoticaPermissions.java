package work.lclpnet.notica.util;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.permissions.*;
import work.lclpnet.notica.NoticaInit;

public enum NoticaPermissions {

    COMMAND_MUSIC_PLAY("command.music.play"),
    COMMAND_MUSIC_PLAY_POSITIONAL("command.music.play.positional"),
    COMMAND_MUSIC_PLAY_OTHER("command.music.play.other"),
    COMMAND_MUSIC_STOP("command.music.stop"),
    COMMAND_MUSIC_STOP_OTHER("command.music.stop.other"),
    COMMAND_MUSIC_SEEK("command.music.seek"),
    COMMAND_MUSIC_SEEK_OTHER("command.music.seek.other"),
    ;

    private final Permission permission;

    NoticaPermissions(String path) {
        this.permission = Permission.Atom.create(NoticaInit.identifier(path));
    }

    public Permission permission() {
        return permission;
    }

    public PermissionProviderCheck<CommandSourceStack> ofAtLeast(PermissionLevel level) {
        return Commands.hasPermission(new NodeOrLevel(permission, level));
    }

    public boolean isBelow(CommandSourceStack source, PermissionLevel level) {
        return !new NodeOrLevel(permission, level).check(source.permissions());
    }

    /** Registers the custom permission check type. Must be called during mod initialization. */
    public static void registerTypes() {
        Registry.register(
                BuiltInRegistries.PERMISSION_CHECK_TYPE,
                NoticaInit.identifier("node_or_level"),
                NodeOrLevel.MAP_CODEC
        );
    }

    /**
     * Passes if the permission set either has the given permission node, or at least the given command level.
     */
    public record NodeOrLevel(Permission node, PermissionLevel level) implements PermissionCheck {

        public static final MapCodec<NodeOrLevel> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Permission.CODEC.fieldOf("node").forGetter(NodeOrLevel::node),
                PermissionLevel.CODEC.fieldOf("level").forGetter(NodeOrLevel::level)
        ).apply(i, NodeOrLevel::new));

        @Override
        public boolean check(PermissionSet source) {
            return source.hasPermission(node) || source.hasPermission(new Permission.HasCommandLevel(level));
        }

        @Override
        public MapCodec<NodeOrLevel> codec() {
            return MAP_CODEC;
        }
    }
}
