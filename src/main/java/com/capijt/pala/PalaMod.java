package com.capijt.pala;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.*;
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
    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    public static final RegistryObject<Block> RUNA = BLOCKS.register("runa",
            () -> new Block(BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).lightLevel(x -> 9)));
    public static final List<RegistryObject<EntityType<Criatura>>> CRIATURAS = new ArrayList<>();
    static {
        String[] n = {"topo_minero", "larva_grava", "escarabajo_cuarzo", "minero_hueco", "lampara_errante", "golem_escombro"};
        float[][] t = {{0.8F, 0.7F}, {0.8F, 0.5F}, {1.1F, 0.8F}, {0.7F, 1.9F}, {0.8F, 1.0F}, {1.5F, 2.6F}};
        for (int i = 0; i < 6; i++) {
            final int k = i;
            CRIATURAS.add(ENTITIES.register(n[k], () -> EntityType.Builder.<Criatura>of(Criatura::new, MobCategory.MONSTER)
                    .sized(t[k][0], t[k][1]).build(n[k])));
        }
    }
    public static final RegistryObject<EntityType<Efecto>> EFECTO = ENTITIES.register("efecto",
            () -> EntityType.Builder.<Efecto>of(Efecto::new, MobCategory.MISC).sized(0.5F, 0.5F)
                    .clientTrackingRange(8).updateInterval(20).build("efecto"));
    public static final RegistryObject<EntityType<Sala>> SALA = ENTITIES.register("sala",
            () -> EntityType.Builder.<Sala>of(Sala::new, MobCategory.MISC).sized(0.5F, 0.5F).build("sala"));
    public static final RegistryObject<Item> RUNA_ITEM = ITEMS.register("runa",
            () -> new BlockItem(RUNA.get(), new Item.Properties()));
    public static final RegistryObject<Item> PICO_ITEM = ITEMS.register("pico_yacimiento",
            () -> new PickaxeItem(Tiers.NETHERITE, new Item.Properties().fireResistant().rarity(Rarity.EPIC)
                    .attributes(PickaxeItem.createAttributes(Tiers.NETHERITE, 2.0F, -2.8F))));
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
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(this::attributes);
        bus.addListener(this::tabs);
        MinecraftForge.EVENT_BUS.addListener(this::commands);
        MinecraftForge.EVENT_BUS.addListener(this::place);
        MinecraftForge.EVENT_BUS.addListener(this::romper);
    }

    private void attributes(EntityAttributeCreationEvent e) {
        e.put(PALA.get(), PalaBoss.attributes().build());
        for (int i = 0; i < 6; i++) e.put(CRIATURAS.get(i).get(), Criatura.attributes(i).build());
    }

    private void tabs(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) e.accept(EGG.get());
        if (e.getTabKey() == CreativeModeTabs.COMBAT) {
            e.accept(PALA_ITEM.get());
            e.accept(FRAGMENTO.get());
        }
    }

    // Durante el combate no se pueden poner ni romper bloques
    private static boolean enCombate(net.minecraft.world.entity.player.Player p) {
        return !p.isCreative() && !p.level().getEntitiesOfClass(PalaBoss.class, p.getBoundingBox().inflate(50),
                PalaBoss::isFighting).isEmpty();
    }

    private void place(BlockEvent.EntityPlaceEvent e) {
        if (e.getEntity() instanceof net.minecraft.world.entity.player.Player p && enCombate(p)) e.setCanceled(true);
    }

    private void romper(BlockEvent.BreakEvent e) {
        if (enCombate(e.getPlayer())) e.setCanceled(true);
    }

    private void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("pala")
                .then(Commands.literal("modo").executes(c -> modo(c.getSource())))
                .then(Commands.literal("arena").requires(s -> s.hasPermission(2)).executes(c -> {
                    BlockPos p = BlockPos.containing(c.getSource().getPosition());
                    Constructor.arena(c.getSource().getLevel(), p);
                    if (c.getSource().getEntity() != null)
                        c.getSource().getEntity().teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 32.5);
                    return 1;
                }))
                .then(Commands.literal("dungeon").requires(s -> s.hasPermission(2)).executes(c -> {
                    Constructor.dungeon(c.getSource().getLevel(), BlockPos.containing(c.getSource().getPosition()));
                    return 1;
                }))
                .then(Commands.literal("recompensa").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("jugadores", StringArgumentType.greedyString())
                                .executes(c -> recompensa(c.getSource(), StringArgumentType.getString(c, "jugadores"))))));
    }

    private static int modo(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        ItemStack viejo = p.getMainHandItem();
        Item otro = viejo.is(PALA_ITEM.get()) ? PICO_ITEM.get() : viejo.is(PICO_ITEM.get()) ? PALA_ITEM.get() : null;
        if (otro == null) return 0;
        ItemStack nuevo = new ItemStack(otro);
        nuevo.applyComponents(viejo.getComponentsPatch()); // conserva encantamientos y desgaste
        p.setItemInHand(InteractionHand.MAIN_HAND, nuevo);
        return 1;
    }

    private static int recompensa(CommandSourceStack src, String texto) {
        List<ServerPlayer> todos = src.getServer().getPlayerList().getPlayers();
        List<ServerPlayer> elegidos = new ArrayList<>();
        for (String n : texto.split("[ ,]+")) {
            if (n.equalsIgnoreCase("todos") || n.equals("@a")) { elegidos.clear(); elegidos.addAll(todos); break; }
            ServerPlayer p = src.getServer().getPlayerList().getPlayerByName(n);
            if (p == null) src.sendFailure(Component.literal("No está conectado: " + n));
            else if (!elegidos.contains(p)) elegidos.add(p);
        }
        for (ServerPlayer p : elegidos)
            for (ItemStack i : new ItemStack[]{new ItemStack(PALA_ITEM.get()), new ItemStack(FRAGMENTO.get(), 8),
                    new ItemStack(Items.DIAMOND, 6), new ItemStack(Items.NETHERITE_SCRAP, 2)})
                if (!p.getInventory().add(i)) p.drop(i, false);
        int total = elegidos.size();
        src.sendSuccess(() -> Component.literal("Recompensa entregada a " + total + " jugador(es)"), true);
        return total;
    }
}
