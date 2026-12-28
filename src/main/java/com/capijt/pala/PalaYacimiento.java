package com.capijt.pala;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class PalaYacimiento extends ShovelItem {
    public PalaYacimiento() {
        super(Tiers.NETHERITE, new Item.Properties().fireResistant().rarity(Rarity.EPIC)
                .attributes(ShovelItem.createAttributes(Tiers.NETHERITE, 4.0F, -3.0F)));
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity user) {
        if (!level.isClientSide && !user.isShiftKeyDown() && state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            boolean floor = Math.abs(user.getXRot()) > 45;
            boolean alongX = user.getDirection().getStepX() != 0;
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                BlockPos p = floor ? pos.offset(a, 0, b) : alongX ? pos.offset(0, a, b) : pos.offset(a, b, 0);
                if (!p.equals(pos) && level.getBlockState(p).is(BlockTags.MINEABLE_WITH_SHOVEL))
                    level.destroyBlock(p, true, user);
            }
        }
        return super.mineBlock(stack, level, state, pos, user);
    }
}
