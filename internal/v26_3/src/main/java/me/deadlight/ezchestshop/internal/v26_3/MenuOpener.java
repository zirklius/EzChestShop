package me.deadlight.ezchestshop.internal.v26_3;

import java.util.List;

import me.deadlight.ezchestshop.utils.SignMenuFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundOpenSignEditorPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.SignTextSlot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;

public final class MenuOpener {

    private MenuOpener() {}

    public static void openMenu(SignMenuFactory.Menu menu, Player player) {
        if (!player.isOnline()) {
            return;
        }

        Location signLocation = player.getLocation().clone().add(0, 4, 0);
        menu.setLocation(signLocation);

        BlockPos position = new BlockPos(signLocation.getBlockX(), signLocation.getBlockY(), signLocation.getBlockZ());
        player.sendBlockChange(signLocation, Material.OAK_SIGN.createBlockData());

        CompoundTag signData = new CompoundTag();
        signData.put("front_text", createSignText(menu));
        signData.put("back_text", createSignText(menu));

        ServerGamePacketListenerImpl connection = ((CraftPlayer) player).getHandle().connection;
        connection.send(new ClientboundBlockEntityDataPacket(position, BlockEntityTypes.SIGN, signData));
        connection.send(new ClientboundOpenSignEditorPacket(position, SignTextSlot.FRONT));

        menu.getFactory().getInputs().put(player.getUniqueId(), menu);
    }

    private static CompoundTag createSignText(SignMenuFactory.Menu menu) {
        List<String> text = menu.getText();
        ListTag messages = new ListTag();

        for (int i = 0; i < Math.min(text.size(), SignMenuFactory.SIGN_LINES); i++) {
            messages.add(StringTag.valueOf(menu.color(text.get(i))));
        }

        CompoundTag signText = new CompoundTag();
        signText.put("messages", messages);
        return signText;
    }
}
