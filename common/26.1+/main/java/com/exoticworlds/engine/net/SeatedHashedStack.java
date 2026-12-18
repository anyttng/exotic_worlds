package com.exoticworlds.engine.net;

import java.util.function.UnaryOperator;

import net.minecraft.network.HashedPatchMap;
import net.minecraft.network.HashedStack;
import net.minecraft.world.item.ItemStack;

record SeatedHashedStack(HashedStack clientStack, UnaryOperator<ItemStack> seat) implements HashedStack {
    static HashedStack of(HashedStack clientStack, UnaryOperator<ItemStack> seat) {
        return clientStack == HashedStack.EMPTY ? clientStack : new SeatedHashedStack(clientStack, seat);
    }

    @Override
    public boolean matches(ItemStack stack, HashedPatchMap.HashGenerator hasher) {
        if (this.clientStack.matches(stack, hasher)) {
            return true;
        }

        ItemStack seated = this.seat.apply(stack);
        return seated != stack && this.clientStack.matches(seated, hasher);
    }
}
