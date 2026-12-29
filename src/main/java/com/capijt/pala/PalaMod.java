package com.capijt.pala;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(PalaMod.ID)
public class PalaMod {
    public static final String ID = "pala";
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);

    public static final RegistryObject<EntityType<PalaBoss>> PALA = ENTITIES.register("pala_ancestral",
            () -> EntityType.Builder.of(PalaBoss::new, MobCategory.MONSTER).sized(2.0F, 5.5F)
                    .fireImmune().clientTrackingRange(10).updateInterval(1).build("pala_ancestral"));
    public static final RegistryObject<EntityType<Topo>> TOPO = ENTITIES.register("topo_minero",
            () -> EntityType.Builder.of(Topo::new, MobCategory.MONSTER).sized(0.6F, 0.5F).build("topo_minero"));

    public static final RegistryObject<EntityType<Roca>> ROCA = ENTITIES.register("roca",
            () -> EntityType.Builder.<Roca>of(Roca::new, MobCategory.MISC).sized(1.2F, 1.2F)
                    .updateInterval(20).build("roca"));

    public static final RegistryObject<Item> EGG = ITEMS.register("pala_spawn_egg",
            () -> new ForgeSpawnEggItem(PALA, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> PALA_ITEM = ITEMS.register("pala_yacimiento", PalaYacimiento::new);
    public static final RegistryObject<Item> FRAGMENTO = ITEMS.register("fragmento_ancestral",
            () -> new Item(new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    public PalaMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener(this::attributes);
        bus.addListener(this::tabs);
        MinecraftForge.EVENT_BUS.addListener(this::commands);
        MinecraftForge.EVENT_BUS.addListener(this::place);
    }

    private void attributes(EntityAttributeCreationEvent e) {
        e.put(PALA.get(), PalaBoss.attributes().build());
        e.put(TOPO.get(), Topo.attributes().build());
    }

    private void tabs(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) e.accept(EGG.get());
        if (e.getTabKey() == CreativeModeTabs.COMBAT) {
            e.accept(PALA_ITEM.get());
            e.accept(FRAGMENTO.get());
        }
    }

    // No se pueden poner bloques durante el combate
    private void place(BlockEvent.EntityPlaceEvent e) {
        if (!(e.getEntity() instanceof net.minecraft.world.entity.player.Player p) || p.isCreative()) return;
        boolean fighting = !p.level().getEntitiesOfClass(PalaBoss.class, p.getBoundingBox().inflate(30),
                PalaBoss::isFighting).isEmpty();
        if (fighting) e.setCanceled(true);
    }

    private void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("pala").requires(s -> s.hasPermission(2))
                .then(Commands.literal("arena").executes(c -> arena(c.getSource()))));
    }

    private static int arena(CommandSourceStack src) {
        ServerLevel level = src.getLevel();
        BlockPos c = BlockPos.containing(src.getPosition());
        for (int x = -26; x <= 26; x++) for (int z = -26; z <= 26; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > 26) continue;
            level.setBlock(c.offset(x, -1, z), ((x * 7 + z * 13) % 5 == 0 ? Blocks.COARSE_DIRT : Blocks.STONE).defaultBlockState(), 2);
            for (int y = 0; y < 14; y++) {
                boolean wall = d > 25 && y < 4;
                level.setBlock(c.offset(x, y, z), (wall ? Blocks.DEEPSLATE_BRICKS : Blocks.AIR).defaultBlockState(), 2);
            }
        }
        PalaBoss boss = PALA.get().create(level);
        if (boss == null) return 0;
        boss.moveTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0, 0);
        level.addFreshEntity(boss);
        if (src.getEntity() != null) src.getEntity().teleportTo(c.getX() + 0.5, c.getY(), c.getZ() + 23.5);
        return 1;
    }
}
