package me.deadlight.ezchestshop.internal.v26_4;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import io.netty.channel.Channel;
import io.netty.channel.ChannelPipeline;
import me.deadlight.ezchestshop.EzChestShop;
import me.deadlight.ezchestshop.utils.NmsHandle;
import me.deadlight.ezchestshop.utils.SignMenuFactory;
import me.deadlight.ezchestshop.utils.UpdateSignListener;
import me.deadlight.ezchestshop.utils.Utils;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Shulker;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.craftbukkit.util.CraftChatMessage;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NullMarked;
import org.slf4j.Logger;

@NullMarked
public final class NmsHandleImpl implements NmsHandle {
    private static final Logger LOGGER = EzChestShop.logger();
    private static final Map<SignMenuFactory, UpdateSignListener> listeners = new ConcurrentHashMap<>();
    private static final Map<Integer, Entity> entities = new ConcurrentHashMap<>();

    @Override
    public void destroyEntity(Player player, int entityId) {
        connection(player).send(new ClientboundRemoveEntitiesPacket(entityId));
        entities.remove(entityId);
    }

    @Override
    public void spawnHologram(Player player, Location location, String line, int id) {
        ArmorStand armorStand = new ArmorStand(level(location), location.getX(), location.getY(), location.getZ());
        armorStand.setInvisible(true);
        armorStand.setMarker(true);
        armorStand.setCustomName(CraftChatMessage.fromStringOrNull(line));
        armorStand.setCustomNameVisible(true);
        armorStand.setNoGravity(true);
        armorStand.setId(id);

        ServerGamePacketListenerImpl connection = connection(player);
        connection.send(createAddEntityPacket(armorStand));
        connection.send(createEntityDataPacket(armorStand));
        entities.put(id, armorStand);
    }

    @Override
    public void spawnFloatingItem(Player player, Location location, ItemStack itemStack, int id) {
        ItemEntity floatingItem = new ItemEntity(level(location), location.getX(), location.getY(), location.getZ(), CraftItemStack.asNMSCopy(itemStack));
        floatingItem.makeFakeItem();
        floatingItem.setNoGravity(true);
        floatingItem.setId(id);
        floatingItem.setDeltaMovement(0, 0, 0);

        ServerGamePacketListenerImpl connection = connection(player);
        connection.send(createAddEntityPacket(floatingItem));
        connection.send(createEntityDataPacket(floatingItem));
        connection.send(new ClientboundSetEntityMotionPacket(floatingItem));
        entities.put(id, floatingItem);
    }

    @Override
    public void renameEntity(Player player, int entityId, String newName) {
        Entity entity = entities.get(entityId);
        if (entity == null) {
            LOGGER.warn("Unable to rename unknown entity {}", entityId);
            return;
        }

        entity.setCustomName(CraftChatMessage.fromStringOrNull(newName));
        connection(player).send(createEntityDataPacket(entity));
    }

    @Override
    public void teleportEntity(Player player, int entityId, Location location) {
        Entity entity = entities.get(entityId);
        if (entity == null) {
            return;
        }

        entity.teleportTo(level(location), location.getX(), location.getY(), location.getZ(), Set.of(), 0, 0, false);
        connection(player).send(new ClientboundTeleportEntityPacket(entity.getId(), PositionMoveRotation.of(entity), Set.of(), entity.onGround()));
    }

    @Override
    public void signFactoryListen(SignMenuFactory signMenuFactory) {
        listeners.put(signMenuFactory, new SignInputListener(signMenuFactory));
    }

    @Override
    public void removeSignMenuFactoryListen(SignMenuFactory signMenuFactory) {
        listeners.remove(signMenuFactory);
    }

    @Override
    public void openMenu(SignMenuFactory.Menu menu, Player player) {
        MenuOpener.openMenu(menu, player);
    }

    @Override
    public void injectConnection(Player player) {
        ChannelPipeline pipeline = channel(player).pipeline();
        pipeline.addBefore("packet_handler", "ecs_listener", new ChannelHandler(player));
    }

    @Override
    public void ejectConnection(Player player) {
        Channel channel = channel(player);
        channel.eventLoop().submit(() -> channel.pipeline().remove("ecs_listener"));
    }

    @Override
    public void showOutline(Player player, Block block, int entityId) {
        Location center = block.getLocation().add(0.5, 0, 0.5);

        Shulker shulker = new Shulker(EntityTypes.SHULKER, level(center));
        shulker.setInvisible(true);
        shulker.setNoGravity(true);
        shulker.setDeltaMovement(0, 0, 0);
        shulker.setId(entityId);
        shulker.setGlowingTag(true);
        shulker.setNoAi(true);
        shulker.setPos(center.getX(), center.getY(), center.getZ());

        ServerGamePacketListenerImpl connection = connection(player);
        connection.send(createAddEntityPacket(shulker));
        connection.send(createEntityDataPacket(shulker));
    }

    public static Map<SignMenuFactory, UpdateSignListener> getListeners() {
        return listeners;
    }

    private static ServerGamePacketListenerImpl connection(Player player) {
        return ((CraftPlayer) player).getHandle().connection;
    }

    private static Channel channel(Player player) {
        return connection(player).connection.channel;
    }

    private static ServerLevel level(Location location) {
        return ((CraftWorld) location.getWorld()).getHandle();
    }

    private static ClientboundAddEntityPacket createAddEntityPacket(Entity entity) {
        return new ClientboundAddEntityPacket(
                entity.getId(), entity.getUUID(),
                entity.getX(), entity.getY(), entity.getZ(),
                entity.getXRot(), entity.getYRot(),
                entity.getType(), 0, entity.getDeltaMovement(), entity.getYHeadRot());
    }

    private static ClientboundSetEntityDataPacket createEntityDataPacket(Entity entity) {
        return new ClientboundSetEntityDataPacket(entity.getId(), entity.getEntityData().getNonDefaultValues());
    }

    private static final class SignInputListener extends UpdateSignListener {
        private final SignMenuFactory factory;

        private SignInputListener(SignMenuFactory factory) {
            this.factory = factory;
        }

        @Override
        public void listen(Player player, String[] lines) {
            SignMenuFactory.Menu menu = factory.getInputs().get(player.getUniqueId());
            if (menu == null) {
                return;
            }

            if (menu.getOwner() != player || !Utils.isCurrentSession(player)) {
                factory.getInputs().remove(player.getUniqueId(), menu);
                if (factory.getInputs().isEmpty()) {
                    factory.unregister();
                }
                return;
            }

            if (!factory.getInputs().remove(player.getUniqueId(), menu)) {
                return;
            }
            setCancelled(true);

            if (menu.isForceClose()) {
                factory.unregister();
                return;
            }

            boolean success = menu.getResponse().test(player, lines);

            if (!success && menu.isReopenIfFail()) {
                EzChestShop.getScheduler().runTaskLater(() -> {
                    if (Utils.isCurrentSession(player)) {
                        menu.open(player);
                    } else {
                        factory.unregister();
                    }
                }, 2L);
            } else {
                factory.unregister();
            }

            EzChestShop.getScheduler().runTaskLater(() -> {
                if (player.isOnline()) {
                    Location location = menu.getLocation();
                    player.sendBlockChange(location, location.getBlock().getBlockData());
                }
            }, 2L);
        }
    }
}
