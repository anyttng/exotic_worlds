package com.exoticworlds.compat.eminus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import com.eminus.render.tree.node.TreeNode;

@Mixin(TreeNode.class)
public interface TreeNodeAccessor {
    @Invoker("hasGivenWay")
    boolean exotic_worlds$hasGivenWay();
}
