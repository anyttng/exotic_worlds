package com.exoticworlds.compat.c2me;

import java.util.function.Function;

import com.ishland.c2me.opts.dfc.common.ast.AstNode;
import com.ishland.c2me.opts.dfc.common.ast.AstTransformer;

final class C2meAstNodes {
    static AstNode transformChildren(AstNode node, AstTransformer transformer,
            Function<AstNode[], AstNode> rebuild) {
        AstNode[] children = node.getChildren();
        AstNode[] transformed = new AstNode[children.length];
        boolean isChanged = false;
        for (int child = 0; child < children.length; child++) {
            transformed[child] = children[child].transform(transformer);
            isChanged |= transformed[child] != children[child];
        }

        return transformer.transform(isChanged ? rebuild.apply(transformed) : node);
    }

    private C2meAstNodes() {
    }
}
