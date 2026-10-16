package me.deadlight.ezchestshop.internal.v26_3;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import me.deadlight.ezchestshop.EzChestShop;
import me.deadlight.ezchestshop.utils.BlockOutline;
import me.deadlight.ezchestshop.utils.UpdateSignListener;
import me.deadlight.ezchestshop.utils.Utils;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

public class ChannelHandler extends ChannelInboundHandlerAdapter {

    private final Player player;

    public ChannelHandler(Player player) {
        this.player = player;
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) {
        if (msg instanceof ServerboundInteractPacket packet) {
            handleInteract(packet);
        }

        if (msg instanceof ServerboundSignUpdatePacket packet) {
            handleSignUpdate(packet);
        }

        ctx.fireChannelRead(msg);
    }

    private void handleInteract(ServerboundInteractPacket packet) {
        if (!Utils.enabledOutlines.contains(player.getUniqueId())) {
            return;
        }

        BlockOutline outline = Utils.activeOutlines.get(packet.entityId());
        if (outline == null) {
            return;
        }

        outline.hideOutline();
        EzChestShop.getScheduler().runTaskLater(outline.block.getLocation(), () -> Bukkit.getPluginManager().callEvent(
                new PlayerInteractEvent(player, Action.RIGHT_CLICK_BLOCK, player.getActiveItem(), outline.block, outline.block.getFace(outline.block), null)), 1);
    }

    private void handleSignUpdate(ServerboundSignUpdatePacket packet) {
        String[] lines = packet.lines().toArray(String[]::new);

        for (UpdateSignListener listener : NmsHandleImpl.getListeners().values()) {
            listener.listen(player, lines);

            if (listener.isCancelled()) {
                return;
            }
        }
    }

}
