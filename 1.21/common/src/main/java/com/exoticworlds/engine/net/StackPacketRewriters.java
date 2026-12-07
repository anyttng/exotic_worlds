package com.exoticworlds.engine.net;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.engine.fold.FoldedCopies;
import com.exoticworlds.engine.seam.ClientPosition;
import com.google.common.base.Suppliers;
import com.mojang.datafixers.util.Pair;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundMerchantOffersPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.phys.Vec3;

final class StackPacketRewriters {
    static ClientboundContainerSetContentPacket containerSetContent(ClientboundContainerSetContentPacket packet,
            TranslationContext context) {
        Supplier<Vec3> mirror = mirrorOf(context);
        if (mirror == null) {
            return packet;
        }

        List<ItemStack> items = FoldedCopies.of(packet.getItems(),
                stack -> ComponentPositions.seatedToward(stack, context, mirror));
        ItemStack carried = ComponentPositions.seatedToward(packet.getCarriedItem(), context, mirror);
        return items == packet.getItems() && carried == packet.getCarriedItem()
                ? packet
                : new ClientboundContainerSetContentPacket(packet.getContainerId(), packet.getStateId(),
                        NonNullList.of(ItemStack.EMPTY, items.toArray(ItemStack[]::new)), carried);
    }

    static ClientboundContainerSetSlotPacket containerSetSlot(ClientboundContainerSetSlotPacket packet,
            TranslationContext context) {
        Supplier<Vec3> mirror = mirrorOf(context);
        ItemStack seated = mirror == null ? packet.getItem()
                : ComponentPositions.seatedToward(packet.getItem(), context, mirror);
        return seated == packet.getItem()
                ? packet
                : new ClientboundContainerSetSlotPacket(packet.getContainerId(), packet.getStateId(), packet.getSlot(),
                        seated);
    }

    static ClientboundSetEquipmentPacket setEquipment(ClientboundSetEquipmentPacket packet,
            TranslationContext context) {
        Supplier<Vec3> seat = Suppliers.memoize(() -> EntitySeat.ofEntity(context, packet.getEntity()).position());
        List<Pair<EquipmentSlot, ItemStack>> slots = FoldedCopies.of(packet.getSlots(), slot -> {
            ItemStack seated = ComponentPositions.seatedToward(slot.getSecond(), context, seat);
            return seated == slot.getSecond() ? slot : Pair.of(slot.getFirst(), seated);
        });
        return slots == packet.getSlots() ? packet : new ClientboundSetEquipmentPacket(packet.getEntity(), slots);
    }

    static ClientboundMerchantOffersPacket merchantOffers(ClientboundMerchantOffersPacket packet,
            TranslationContext context) {
        Supplier<Vec3> mirror = mirrorOf(context);
        if (mirror == null) {
            return packet;
        }

        MerchantOffers offers = new MerchantOffers();
        boolean isMoved = false;
        for (MerchantOffer offer : packet.getOffers()) {
            MerchantOffer seated = seatedOffer(offer, context, mirror);
            isMoved |= seated != offer;
            offers.add(seated);
        }

        return isMoved
                ? new ClientboundMerchantOffersPacket(packet.getContainerId(), offers, packet.getVillagerLevel(),
                        packet.getVillagerXp(), packet.showProgress(), packet.canRestock())
                : packet;
    }

    private static MerchantOffer seatedOffer(MerchantOffer offer, TranslationContext context, Supplier<Vec3> mirror) {
        ItemCost costA = seatedCost(offer.getItemCostA(), context, mirror);
        ItemCost heldCostB = offer.getItemCostB().orElse(null);
        ItemCost costB = heldCostB == null ? null : seatedCost(heldCostB, context, mirror);
        ItemStack result = ComponentPositions.seatedToward(offer.getResult(), context, mirror);
        if (costA == offer.getItemCostA() && costB == heldCostB && result == offer.getResult()) {
            return offer;
        }

        MerchantOffer seated = new MerchantOffer(costA, Optional.ofNullable(costB), result, offer.getUses(),
                offer.getMaxUses(), offer.getXp(), offer.getPriceMultiplier(), offer.getDemand());
        seated.setSpecialPriceDiff(offer.getSpecialPriceDiff());
        return seated;
    }

    private static ItemCost seatedCost(ItemCost cost, TranslationContext context, Supplier<Vec3> mirror) {
        DataComponentPredicate components = ComponentPositions.seatedToward(cost.components(), context, mirror);
        return components == cost.components() ? cost : new ItemCost(cost.item(), cost.count(), components);
    }

    private static @Nullable Supplier<Vec3> mirrorOf(TranslationContext context) {
        ClientPosition clientPosition = context.clientPosition();
        if (!clientPosition.isForDimension(context.dimension())) {
            return null;
        }

        Vec3 mirror = new Vec3(clientPosition.getX(), 0.0, clientPosition.getZ());
        return () -> mirror;
    }

    private StackPacketRewriters() {
    }
}
