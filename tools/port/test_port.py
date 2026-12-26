"""Tests of the port tool: python -I tools/port/test_port.py"""
import json
import os
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import port  # noqa: E402

RULES = port.target_module('rules', 'neoforge-1.21.1').RULES

SAMPLE = '''package a;

import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.transfer.item.ItemResource;
import com.geckolib.animation.state.AnimationTest;

public class Mill extends BlockEntity {
    void tick(ServerLevel level) {
        Identifier id = Identifier.fromNamespaceAndPath("a", "b");
        player.sendOverlayMessage(Component.literal("x"));
        int top = level.getMaxY();
        target.hurtServer(level, source, 4f);
        mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20));
        int burn = stack.getBurnTime(null, level.fuelValues());
        boolean fuel = helper.getLevel().fuelValues().isFuel(stack);
        living.hurtServer((ServerLevel) level, source, 2f);
        level.updateNeighborsAt(worldPosition, getBlockState().getBlock(), null);
    }
}

class Hot extends Block {
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
        effects.apply(InsideBlockEffectType.FIRE_IGNITE);
        super.entityInside(state, level, pos, entity, effects, precise);
    }
}

class Walker extends Monster {}
'''


class RewriteTest(unittest.TestCase):
    def test_rewrites_and_is_idempotent(self):
        once = port.rewrite(SAMPLE, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        for expected in ('import net.minecraft.resources.ResourceLocation;', 'zenocompat.transfer.item.ItemResource',
                         'software.bernie.geckolib.animation.AnimationState', 'extends zenocompat.ZBlockEntity',
                         'ResourceLocation id = ResourceLocation.fromNamespaceAndPath',
                         'zenocompat.ZPlayers.overlay(player, ', '(level.getMaxBuildHeight() - 1)',
                         'target.hurt(source, 4f)', 'MobEffects.MOVEMENT_SLOWDOWN', 'extends zenocompat.entity.ZMonster',
                         'int burn = stack.getBurnTime(null);', 'zenocompat.FuelValues.of(helper.getLevel()).isFuel(stack)',
                         'void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) { '
                         'zenocompat.entity.InsideBlockEffectApplier effects = zenocompat.entity.InsideBlockEffectApplier.immediate(entity); '
                         'boolean precise = true;', 'super.entityInside(state, level, pos, entity);'):
            self.assertIn(expected, once)

    def test_set_block_flags_reach_the_removal_hooks(self):
        src = ('''class A {
    void f(ServerLevel level, BlockPos pos, BlockState state, int flags) {
        level.setBlock(pos, state, Block.UPDATE_ALL);
        level.setBlock(pos, state, 3);
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        boolean ok = this.level.setBlock(pos.above(2), Blocks.AIR.defaultBlockState(), 2);
        if (getLevel().setBlock(pos, state, Block.UPDATE_ALL | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS)) {}
        level.setBlock(pos, state, flags, 4);
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(pos, state, FLAGS);
        level.setBlock(pos, state, Block.UPDATE_ALL & ~Block.UPDATE_NEIGHBORS);
        level.setBlock(pos, state, Block.UPDATE_CLIENTS + 16);
        grid.setBlock(x, y, z);
        level.setBlockAndUpdate(pos, state);
    }
}
''')
        once = port.rewrite(src, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        for expected in ('level.setBlock(pos, state, Block.UPDATE_ALL);', 'level.setBlock(pos, state, 3);',
                         'zenocompat.BlockFlags.setBlock(level, pos, state, Block.UPDATE_CLIENTS);',
                         'boolean ok = zenocompat.BlockFlags.setBlock(this.level, pos.above(2), Blocks.AIR.defaultBlockState(), 2);',
                         'zenocompat.BlockFlags.setBlock(getLevel(), pos, state, Block.UPDATE_ALL | '
                         'zenocompat.BlockFlags.SKIP_BLOCK_ENTITY_SIDEEFFECTS)',
                         'zenocompat.BlockFlags.setBlock(level, pos, state, flags, 4);',
                         'zenocompat.BlockFlags.setBlock(level, pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);',
                         'zenocompat.BlockFlags.setBlock(level, pos, state, FLAGS);',
                         'zenocompat.BlockFlags.setBlock(level, pos, state, Block.UPDATE_ALL & ~Block.UPDATE_NEIGHBORS);',
                         'zenocompat.BlockFlags.setBlock(level, pos, state, Block.UPDATE_CLIENTS + 16);', 'grid.setBlock(x, y, z);', 'level.setBlockAndUpdate(pos, state);'):
            self.assertIn(expected, once)

    def test_set_block_flags_in_a_constant(self):
        src = ('class B {' + chr(10) + '    private static final int OVERWRITE = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;' + chr(10)
               + '    void f() { level.setBlock(pos, state, OVERWRITE); level.setBlock(pos, state, OTHER); }' + chr(10) + '}' + chr(10))
        once = port.rewrite(src, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        self.assertIn('zenocompat.BlockFlags.setBlock(level, pos, state, OVERWRITE);', once)
        self.assertIn('level.setBlock(pos, state, OTHER);', once)

    def test_breathing_underwater_is_water_only(self):
        src = 'class A extends Monster {\n    @Override\n    public boolean canBreatheUnderwater() { return true; }\n}\n'
        once = port.rewrite(src, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        self.assertIn('fluidType == net.neoforged.neoforge.common.NeoForgeMod.WATER_TYPE.value() ? !breathesUnderwater() '
                      ': super.canDrownInFluidType(fluidType);', once)
        self.assertIn('public boolean breathesUnderwater() { return true; }', once)

    def test_vegetation_support_includes_farmland(self):
        src = ('class A {\n    boolean f(BlockState state, LevelReader level, BlockPos pos) {\n'
               '        boolean a = state.is(BlockTags.SUPPORTS_VEGETATION);\n'
               '        boolean b = !level.getBlockState(pos.below()).is(BlockTags.SUPPORTS_VEGETATION);\n'
               '        var tag = BlockTags.SUPPORTS_VEGETATION;\n        return a;\n    }\n}\n')
        once = port.rewrite(src, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        self.assertIn('(state.is(BlockTags.DIRT) || state.getBlock() instanceof net.minecraft.world.level.block.FarmBlock)', once)
        self.assertIn('!(level.getBlockState(pos.below()).is(BlockTags.DIRT) || level.getBlockState(pos.below()).getBlock() '
                      'instanceof net.minecraft.world.level.block.FarmBlock)', once)
        self.assertIn('var tag = BlockTags.DIRT;', once)
        self.assertNotIn('SUPPORTS_VEGETATION', once)

    def test_kill_credit_keeps_its_duration(self):
        src = ('''class A {
    void f(LivingEntity boss, Player p) {
        boss.setLastHurtByPlayer(p, 100);
        if (killer != null) setLastHurtByPlayer(killer, 100);
        e.getBoss().setLastHurtByPlayer(level.getPlayerByUUID(id), TIME);
    }
}
''')
        once = port.rewrite(src, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        for expected in ('zenocompat.entity.KillCredit.remember(boss, p, 100);',
                         'zenocompat.entity.KillCredit.remember(this, killer, 100);',
                         'zenocompat.entity.KillCredit.remember(e.getBoss(), level.getPlayerByUUID(id), TIME);'):
            self.assertIn(expected, once)

    def test_inflicted_damage_is_before_absorption(self):
        once = port.rewrite('boolean b = event.getInflictedDamage() > 0 && e.x().getInflictedDamage() < 1;', RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        self.assertIn('zenocompat.event.DamageEvents.inflictedDamage(event) > 0', once)
        self.assertIn('zenocompat.event.DamageEvents.inflictedDamage(e.x()) < 1', once)

    def test_entity_packages_and_item_calls(self):
        src = ('''import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.animal.Pig;
class A {
    void f(ItemStack gun, Player shooter, ServerLevel level) {
        double d = gun.getAttributeModifiers().compute(Attributes.ATTACK_DAMAGE, 1.0, EquipmentSlot.MAINHAND);
        boolean fired = gun.getItem().releaseUsing(gun, level, shooter, 72000);
        gun.getItem().inventoryTick(gun, level, shooter, EquipmentSlot.MAINHAND);
    }
}
''')
        once = port.rewrite(src, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        for expected in ('import net.minecraft.world.entity.animal.Cow;', 'import net.minecraft.world.entity.animal.IronGolem;',
                         'import net.minecraft.world.entity.monster.Zombie;', 'import net.minecraft.world.entity.animal.Pig;',
                         'zenocompat.item.Stacks.computeAttribute(gun.getAttributeModifiers(), Attributes.ATTACK_DAMAGE, 1.0',
                         'zenocompat.item.Stacks.releaseUsing(gun, level, shooter, 72000)',
                         'zenocompat.item.Stacks.inventoryTick(gun, level, shooter, EquipmentSlot.MAINHAND)'):
            self.assertIn(expected, once)

    def test_register_helpers_skip_events(self):
        out = port.rewrite('ITEMS.registerItem("a", Foo::new);\nevent.registerItem(ext, ITEM);\nclientEvent.registerBlock(x, B);\n', RULES)
        self.assertIn('zenocompat.ZReg.item(ITEMS, "a", Foo::new)', out)
        self.assertIn('event.registerItem(ext, ITEM)', out)
        self.assertIn('clientEvent.registerBlock(x, B)', out)

    def test_capability_registrations(self):
        text = ('''class C {
    static void caps(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.Energy.ITEM, (stack, access) -> handler(stack, access), items);
        event.registerItem(ModCaps.GAS_ITEM, (stack, access) -> gas(access), canister);
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, port, (be, side) -> be.items());
        var fluids = ItemAccess.forStack(stack).getCapability(Capabilities.Fluid.ITEM);
        ITEMS.registerItem("x", Item::new);
    }
}
''')
        once = port.rewrite(text, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        for expected in ('zenocompat.caps.ZCaps.registerItem(event, zenocompat.caps.ZCaps.Energy.ITEM, (stack, access)',
                         'zenocompat.caps.ZCaps.registerItem(event, ModCaps.GAS_ITEM,',
                         'zenocompat.caps.ZCaps.registerBlockEntity(event, zenocompat.caps.ZCaps.Item.BLOCK, port,',
                         'getCapability(zenocompat.caps.ZCaps.Fluid.ITEM)', 'zenocompat.ZReg.item(ITEMS, "x"'):
            self.assertIn(expected, once)

    def test_container_helper_value_io(self):
        text = ('class B { void s(ValueOutput o) { net.minecraft.world.ContainerHelper.saveAllItems(o, items); '
                'ContainerHelper.loadAllItems(i, items); } }\n')
        once = port.rewrite(text, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        self.assertIn('zenocompat.storage.Containers.saveAllItems(o, items)', once)
        self.assertIn('zenocompat.storage.Containers.loadAllItems(i, items)', once)

    def test_game_test_calls(self):
        text = (
            'helper.fail(Component.literal("no " + x));\n'
            'manager.byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,\n'
            '        ResourceLocation.fromNamespaceAndPath("a", id)));\n'
            'state.getAnalogOutputSignal(helper.getLevel(), tank.getBlockPos(), Direction.NORTH);\n'
            'pipe.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved.get(i)));\n'
            'shaped.getIngredients().stream().flatMap(java.util.Optional::stream);\n'
            'recipe.placementInfo().ingredients().getFirst();\n'
            'new AmethystClusterBlock(7.0F, 10.0F, p);\n'
            'private static ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> key(String n) { return ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("a", n.name())); }\n'
            'recipe.items().get(0).ingredient().items().findFirst(); fluid.ingredient().fluids();\n'
            'Direction.getNearest(a.getX() - b.getX(), 0, c, Direction.WEST);\n'
            'import net.minecraft.world.entity.animal.pig.Pig;\n')
        once = port.rewrite(text, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        for expected in ('helper.fail("no " + x);', 'manager.byKey(ResourceLocation.fromNamespaceAndPath("a", id))',
                         '.getAnalogOutputSignal(helper.getLevel(), tank.getBlockPos());',
                         'pipe.loadWithComponents(saved.get(i), helper.getLevel().registryAccess());',
                         'shaped.getIngredients().stream();', 'recipe.getIngredients().getFirst();',
                         'zenocompat.ZBlocks.amethystCluster(7.0F, 10.0F, p)',
                         'net.minecraft.resources.ResourceLocation key(String n) { return ResourceLocation.fromNamespaceAndPath("a", n.name()); }',
                         'zenocompat.Ingredients.items(recipe.items().get(0).ingredient()).findFirst()',
                         'zenocompat.Ingredients.fluids(fluid.ingredient())',
                         'zenocompat.Directions.getNearest(a.getX() - b.getX(), 0, c, Direction.WEST)',
                         'import net.minecraft.world.entity.animal.Pig;'):
            self.assertIn(expected, once)

    def test_server_api_differences(self):
        text = (
            'import net.minecraft.world.entity.monster.zombie.Zombie;\n'
            'import net.minecraft.world.entity.animal.pig.Pig;\n'
            'Registry<Biome> biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);\n'
            'var structures = nightmare.registryAccess().lookupOrThrow(Registries.STRUCTURE);\n'
            'var found = structures.get(id).orElse(null); var tag = structures.get(SurveyMapItem.tag(category));\n'
            'var placed = nightmare.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE); var f = placed.getValue(id);\n'
            'var types = level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE); types.getOrThrow(KEY).is(tag); types.get(KEY);\n'
            'var kept = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT); kept.getOrThrow(Enchantments.FORTUNE);\n'
            'MachineBlockEntity m = helper.getBlockEntity(new BlockPos(0, 3, 2), MachineBlockEntity.class);\n'
            'pump.kill(level); other.kill(helper.getLevel());\n'
            'boolean found = biome.getMobSettings().getMobs(MobCategory.MONSTER).unwrap().stream()\n'
            '        .anyMatch(w -> w.value().type() == type);\n'
            'level.getServer().getRecipeManager().recipeMap().byType(TYPE.get());\n'
            'boolean eats = item.use(level, player, hand).consumesAction();\n'
            'ItemPredicate.Builder.item()\n    .of(BuiltInRegistries.ITEM, Items.DIAMOND).build();\n')
        once = port.rewrite(text, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        for expected in ('import net.minecraft.world.entity.monster.Zombie;', 'import net.minecraft.world.entity.animal.Pig;',
                         'Registry<Biome> biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);',
                         'var structures = nightmare.registryAccess().registryOrThrow(Registries.STRUCTURE);',
                         'structures.getHolder(id).orElse(null)', 'structures.getTag(SurveyMapItem.tag(category))',
                         'placed.get(id)', 'types.getHolderOrThrow(KEY).is(tag)',
                         'kept.getOrThrow(Enchantments.FORTUNE)', 'lookupOrThrow(Registries.ENCHANTMENT)',
                         '((MachineBlockEntity) helper.getBlockEntity(new BlockPos(0, 3, 2)))',
                         'pump.kill(); other.kill();', 'anyMatch(w -> w.type == type)',
                         '.getAllRecipesFor(TYPE.get())', 'item.useItem(level, player, hand).consumesAction()',
                         '.of(Items.DIAMOND)'):
            self.assertIn(expected, once)

    def test_small_api_differences(self):
        text = ('class C { void f(ServerPlayer player, ItemStack stack, Entity net) {\n'
                '    ServerLevel level = player.level();\n'
                '    ServerLevel other = mob.level();\n'
                '    player.getCooldowns().addCooldown(player.getItemInHand(hand), 5);\n'
                '    player.getCooldowns().addCooldown(new ItemStack(Items.STONE), 5);\n'
                '    player.startRiding(this, true, true);\n'
                '    target.hurtOrSimulate(source, 2f);\n'
                '    boolean solid = state.isSolidRender();\n'
                '    boolean locked = container.isLocked();\n'
                '    Vec3 before = oldPosition(); Vec3 other = mob.oldPosition();\n'
                '    int a = level.getMaxLocalRawBrightness(pos); int b = player.level().getMaxLocalRawBrightness(BlockPos.containing(player.getEyePosition()));\n'
                '    int c = level.getMaxLocalRawBrightness(pos, 10);\n'
                '    AttachmentType.builder(() -> List.<Long>of()).serialize(Codec.LONG.listOf().fieldOf("ready")).copyOnDeath();\n'
                '    AttachmentType.builder(Optional::<GlobalPos>empty).serialize(GlobalPos.CODEC.optionalFieldOf("pos")).build();\n'
                '    controllers.add(new AnimationController<Walker>(this, "main", 3, test -> {\n'
                '        if (frozen) return PlayState.PAUSE;\n'
                '        return PlayState.STOP;\n    }));\n'
                '} }\n')
        once = port.rewrite(text, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        for expected in ('ServerLevel level = player.serverLevel();', 'ServerLevel other = (ServerLevel) mob.level();', 'addCooldown(player.getItemInHand(hand).getItem(), 5)',
                         'addCooldown(Items.STONE, 5)', 'player.startRiding(this, true);', 'target.hurt(source, 2f);',
                         'state.isSolidRender(zenocompat.Worlds.EMPTY, zenocompat.Worlds.ORIGIN)',
                         'zenocompat.storage.Locks.isLocked(container)', 'zenocompat.Worlds.oldPosition(this)',
                         'zenocompat.Worlds.oldPosition(mob)', 'zenocompat.Worlds.maxLocalRawBrightness(level, pos)',
                         'zenocompat.Worlds.maxLocalRawBrightness(player.serverLevel(), BlockPos.containing(player.getEyePosition()))',
                         'level.getMaxLocalRawBrightness(pos, 10)', '.serialize(Codec.LONG.listOf().fieldOf("ready").codec())',
                         '.serialize(GlobalPos.CODEC.optionalFieldOf("pos").codec())',
                         'if (frozen) { test.getController().setAnimationSpeed(0); return PlayState.CONTINUE; }'):
            self.assertIn(expected, once)

    def test_particle_flags(self):
        text = ('void f() {\n'
                '    level.sendParticles(dust, true, false, p.x, p.y, p.z, 1, 0, 0, 0, 0);\n'
                '    level.sendParticles(ParticleTypes.ASH, false, false, x, y, z, 1, 0, 0, 0, 0);\n'
                '    level.sendParticles(player, MARK, true, false, x, y, z, 3, 0, 0, 0, 0);\n}\n')
        once = port.rewrite(text, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        for expected in ('zenocompat.ZParticles.sendFar(level, dust, p.x', 'level.sendParticles(ParticleTypes.ASH, x,',
                         'level.sendParticles(player, MARK, true, x,'):
            self.assertIn(expected, once)

    def test_client_call_differences(self):
        text = ('class C { void f(Minecraft mc, SoundInstance sound, KeyMapping key, KeyEvent event, ViewportEvent.RenderFog fogEvent) {\n'
                '    var fog = fogEvent.getFogData();\n'
                '    mc.getSoundManager().updateCategoryVolume(SoundSource.AMBIENT, 0.5f);\n'
                '    var id = sound.getIdentifier();\n'
                '    float t = player.getTicksUsingItem(partial);\n'
                '    int top = menuControlsTop();\n'
                '    var feature = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).getValue(id);\n'
                '    boolean down = InputConstants.isKeyDown(minecraft.getWindow(), 65);\n'
                '    boolean hit = key.matches(event);\n'
                '    float r = ARGB.redFloat(color); int c = ARGB.colorFromFloat(1f, r, 0f, 0f);\n'
                '    Vec3 s = mc.gameRenderer.projectPointToScreen(corner);\n'
                '    var plane = camera.getNearPlane(fov);\n'
                '} }\n')
        once = port.rewrite(text, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        for expected in ('zenocompat.client.FogData.of(fogEvent)',
                         'zenocompat.client.SoundGains.update(mc.getSoundManager(), SoundSource.AMBIENT, 0.5f)', 'sound.getLocation()',
                         '(player.isUsingItem() ? player.getTicksUsingItem() + partial : 0.0F)', 'int top = 196;',
                         'registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(id)',
                         'InputConstants.isKeyDown(minecraft.getWindow().getWindow(), 65)', 'key.matches(event.key(), event.scancode())',
                         'zenocompat.ZColors.redFloat(color)', 'zenocompat.ZColors.colorFromFloat(1f',
                         'zenocompat.client.GameRenderers.projectPointToScreen(mc.gameRenderer, corner)', 'camera.getNearPlane()'):
            self.assertIn(expected, once)

    def test_sound_play_result(self):
        text = 'var r = Minecraft.getInstance().getSoundManager().play(sound);\nmc.getSoundManager().play(a);\n'
        once = port.rewrite(text, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        self.assertIn('var r = zenocompat.client.SoundPlayer.play(Minecraft.getInstance().getSoundManager(), sound);', once)
        self.assertIn('zenocompat.client.SoundPlayer.play(mc.getSoundManager(), a);', once)

    def test_leaves_other_code_alone(self):
        text = 'class A extends Thing { int x = Items.IRON_INGOT.hashCode(); }\n'
        self.assertEqual(text, port.rewrite(text, RULES))


class ConverterTest(unittest.TestCase):
    def test_fluid_container_item_model(self):
        convert = port.target_module('converters', 'neoforge-1.21.1')
        model = convert.fluid_container({'type': 'neoforge:fluid_container', 'fluid': 'a:oil',
                                         'textures': {'base': 'minecraft:item/bucket'}})
        self.assertEqual(model, {'parent': 'neoforge:item/default', 'loader': 'neoforge:fluid_container', 'fluid': 'a:oil',
                                 'textures': {'base': 'minecraft:item/bucket'}})
        self.assertIsNone(convert.fluid_container({'type': 'minecraft:model', 'model': 'a:item/b'}))

    def test_display_context_item_model(self):
        convert = port.target_module('converters', 'neoforge-1.21.1')
        model = convert.display_transforms({
            'type': 'minecraft:select', 'property': 'minecraft:display_context',
            'cases': [{'when': ['gui'], 'model': {'type': 'minecraft:model', 'model': 'a:item/icon'}},
                      {'when': 'ground', 'model': {'type': 'minecraft:model', 'model': 'a:item/ground'}}],
            'fallback': {'type': 'a:glowing', 'model': 'a:item/in_hand'}}, lambda name: name == 'a:item/icon')
        self.assertEqual(model, {'loader': 'neoforge:separate_transforms', 'gui_light': 'front', 'base': {'parent': 'a:item/in_hand'},
                                 'perspectives': {'gui': {'parent': 'a:item/icon'}, 'ground': {'parent': 'a:item/ground'}}})
        self.assertIsNone(convert.display_transforms({'type': 'minecraft:model', 'model': 'a:item/b'}))
        # a case that names the item's own model file gets the copy of that file
        own = convert.display_transforms({'type': 'minecraft:select', 'property': 'minecraft:display_context',
                                          'cases': [{'when': ['gui'], 'model': {'type': 'minecraft:model', 'model': 'a:item/gun'}}],
                                          'fallback': {'type': 'minecraft:model', 'model': 'a:item/gun_3d'}}, lambda name: False, 'a:item/gun')
        self.assertEqual(own['perspectives'], {'gui': {'parent': 'a:item/gun_flat'}})
        self.assertEqual(own['base'], {'parent': 'a:item/gun_3d'})

    def test_using_item_condition(self):
        convert = port.target_module('converters', 'neoforge-1.21.1')
        node = {'type': 'minecraft:condition', 'property': 'minecraft:using_item',
                'on_false': {'type': 'minecraft:model', 'model': 'a:item/shield'},
                'on_true': {'type': 'minecraft:model', 'model': 'a:item/shield_blocking'}}
        self.assertEqual(convert.using_item(node), ('a:item/shield', 'a:item/shield_blocking'))
        self.assertIsNone(convert.using_item({'type': 'minecraft:model', 'model': 'a:item/b'}))
        node['property'] = 'minecraft:broken'
        self.assertIsNone(convert.using_item(node))

    def test_has_component_condition(self):
        convert = port.target_module('converters', 'neoforge-1.21.1')

        def select(gui, other):
            return {'type': 'minecraft:select', 'property': 'minecraft:display_context',
                    'cases': [{'when': ['gui'], 'model': {'type': 'minecraft:model', 'model': gui}}],
                    'fallback': {'type': 'minecraft:model', 'model': other}}
        node = {'type': 'minecraft:condition', 'property': 'minecraft:has_component', 'component': 'a:energy',
                'on_true': select('a:item/saber', 'a:item/saber_3d'), 'on_false': select('a:item/saber_off', 'a:item/saber_off_3d')}
        off, on = convert.has_component_models(node, lambda name: True, 'a:item/saber')
        self.assertEqual(off['loader'], 'neoforge:separate_transforms')
        self.assertEqual(off['base'], {'parent': 'a:item/saber_off_3d'})
        self.assertEqual(off['perspectives'], {'gui': {'parent': 'a:item/saber_off'}})
        self.assertEqual(off['overrides'], [{'predicate': {'zenocompat:has_component/a/energy': 1}, 'model': 'a:item/saber_on'}])
        self.assertEqual(on['base'], {'parent': 'a:item/saber_3d'})
        self.assertEqual(on['perspectives'], {'gui': {'parent': 'a:item/saber_flat'}})
        self.assertEqual(on['gui_light'], 'front')
        plain = dict(node, on_false={'type': 'minecraft:model', 'model': 'a:item/saber_off'})
        self.assertEqual(convert.has_component_models(plain, lambda name: False, 'a:item/saber')[0]['parent'], 'a:item/saber_off')
        self.assertIsNone(convert.has_component_models({'type': 'minecraft:model', 'model': 'a:item/b'}))
        self.assertIsNone(convert.has_component_models(dict(node, property='minecraft:broken')))

    def test_emitting_elements_light_their_faces(self):
        convert = port.target_module('converters', 'neoforge-1.21.1')
        model = convert.model({'elements': [{'light_emission': 12, 'faces': {'north': {'texture': '#a'}}},
                                            {'faces': {'south': {'texture': '#a'}}}]})
        self.assertEqual(model['elements'][0]['faces']['north']['neoforge_data'], {'block_light': 12, 'sky_light': 12})
        self.assertNotIn('neoforge_data', model['elements'][1]['faces']['south'])

    def test_approximations_are_reported(self):
        convert = port.target_module('converters', 'neoforge-1.21.1')
        convert.REPORT.clear()
        model = convert.model({'textures': {'a': 'x'}, 'elements': [
            {'rotation': {'x': 90, 'y': 90, 'origin': [8, 8, 8]}, 'faces': {}},
            {'rotation': {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45}, 'faces': {}}]}, 'assets/a/models/block/b.json')
        self.assertEqual(model['loader'], 'neoforge:composite')
        turned, plain = model['children']['part0'], model['children']['part1']
        self.assertEqual(turned['transform'], {'origin': [0.5, 0.5, 0.5], 'rotation': [0.5, 0.5, -0.5, 0.5]})
        self.assertEqual(turned['elements'][0]['rotation']['angle'], 0.0)
        self.assertNotIn('transform', plain)
        self.assertEqual(plain['textures'], {'a': 'x'})
        convert.REPORT.clear()
        convert.biome({'attributes': {'minecraft:visual/ambient_particles': [
            {'particle': {'type': 'minecraft:ash'}, 'probability': 0.1}, {'particle': {'type': 'minecraft:flame'}, 'probability': 0.2}]},
            'effects': {}, 'temperature': 0.5, 'downfall': 0.5}, 'data/a/worldgen/biome/c.json')
        self.assertTrue(any('ambient particles reduced to the most frequent one' in line for line in convert.REPORT))
        convert.REPORT.clear()


CLIENT_SAMPLE = '''package a;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.gizmos.Gizmos;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSource;

final class Sign implements BlockEntityRenderer<SignBlockEntity, Sign.State> {
    Sign(BlockEntityRendererProvider.Context context) {
        this.font = context.font();
        this.items = context.getItemModelResolver();
    }

    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        RenderType type = RenderTypes.lightning();
    }

    boolean keys(KeyEvent event) {
        if (box.keyPressed(event)) return true;
        return super.keyPressed(event);
    }

    void listen(IEventBus bus) {
        bus.addListener((RegisterColorHandlersEvent.BlockTintSources event) -> {});
    }
}
'''


class ClientRenderRulesTest(unittest.TestCase):
    def test_rewrites_and_is_idempotent(self):
        once = port.rewrite(CLIENT_SAMPLE, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        for expected in ('import zenocompat.client.renderer.SubmitNodeCollector;',
                         'import zenocompat.client.renderer.blockentity.BlockEntityRenderer;',
                         'import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;',
                         'import zenocompat.client.renderer.blockentity.state.BlockEntityRenderState;',
                         'import net.minecraft.client.renderer.entity.EntityRendererProvider;',
                         'import zenocompat.client.renderer.entity.state.ThrownItemRenderState;',
                         'import zenocompat.client.renderer.feature.ModelFeatureRenderer;',
                         'import net.minecraft.client.renderer.RenderType;',
                         'import zenocompat.client.renderer.rendertype.RenderTypes;',
                         'import zenocompat.client.renderer.state.level.CameraRenderState;',
                         'import zenocompat.client.KeyEvent;', 'import zenocompat.client.color.BlockTintSource;',
                         'import zenocompat.client.gizmos.Gizmos;', 'import zenocompat.client.network.ClientPacketDistributor;',
                         'this.font = context.getFont();',
                         'this.items = zenocompat.client.renderer.item.ItemModelResolver.of(context);',
                         '(zenocompat.client.color.BlockTintSourcesEvent event)',
                         'box.keyPressed(event.key(), event.scancode(), event.modifiers())',
                         'import zenocompat.client.renderer.block.FluidModel;', 'import zenocompat.client.resources.model.sprite.Material;',
                         'import zenocompat.client.event.RegisterFluidModelsEvent;', 'import zenocompat.client.fluid.FluidTintSource;', 'return super.keyPressed(event);'):
            self.assertIn(expected, once)

    def test_leaves_1_21_1_rendering_alone(self):
        text = ('import net.minecraft.client.renderer.RenderType;\n'
                'import net.minecraft.client.renderer.entity.EntityRendererProvider;\n'
                'class R { Font f = context.getFont(); RenderType t = RenderType.lightning(); }\n')
        self.assertEqual(text, port.rewrite(text, RULES))


CLIENT_SCREEN_SAMPLE = """package a;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.minecraft.util.ARGB;

class Editor extends Screen {
    void init(IEventBus bus) {
        bus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.HOTBAR, id, Hud::render));
        bus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(id, Hud::render));
    }
    void scene(ServerPlayer player, Inventory inv, NativeImage image) {
        ServerLevel level = player.level();
        inv.setSelectedSlot(0);
        boolean shift = Minecraft.getInstance().hasShiftDown();
        image.setPixel(x, y, 0xFF00FF00);
        int c = image.getPixel(x, y);
        var texture = new DynamicTexture(() -> "Display " + pos.toShortString(), w, h, true);
        Screenshot.grab(dir, name, target, 1, msg -> log(name));
        button.onPress(new KeyEvent(257, 0, 0));
        mc.resizeGui(); mc.getToastManager().clear(); new ClientboundSetHeldSlotPacket(slot);
        net.minecraft.world.level.ChunkPos here = net.minecraft.world.level.ChunkPos.containing(pos);
        int s1 = ARGB.scaleRGB(color, 0.5F), s2 = ARGB.srgbLerp(0.5F, a, b);
        faces[i].setPixel(x, y, 0);
    }
}
"""


class ClientScreenRulesTest(unittest.TestCase):
    def test_rewrites_and_is_idempotent(self):
        once = port.rewrite(CLIENT_SCREEN_SAMPLE, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        for expected in ('class Editor extends zenocompat.client.ZScreen',
                         'import zenocompat.client.renderer.blockentity.BeaconRenderer;',
                         'event -> zenocompat.client.GuiLayers.registerAbove(event, VanillaGuiLayers.HOTBAR, id, Hud::render)'.replace('event ->', 'event) ->'),
                         'zenocompat.client.GuiLayers.registerAboveAll(e, id, Hud::render)',
                         'ServerLevel level = player.serverLevel();', 'inv.selected = 0;',
                         'net.minecraft.client.gui.screens.Screen.hasShiftDown()',
                         'zenocompat.client.NativeImages.setPixel(image, x, y, 0xFF00FF00);',
                         'zenocompat.client.NativeImages.getPixel(image, x, y)',
                         'new DynamicTexture(w, h, true)', 'Screenshot.grab(dir, name, target, msg ->', 'button.onPress();',
                         'mc.resizeDisplay();', 'mc.getToasts().clear();', 'new ClientboundSetCarriedItemPacket(slot);',
                         'net.minecraft.world.level.ChunkPos here = new net.minecraft.world.level.ChunkPos(pos);',
                         'zenocompat.ZColors.scaleRGB(color, 0.5F)', 'FastColor.ARGB32.lerp(0.5F, a, b)',
                         'zenocompat.client.NativeImages.setPixel(faces[i], x, y, 0);'):
            self.assertIn(expected, once)



GECKOLIB_SAMPLE = """package a;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

class Blade<T extends Entity & GeoAnimatable, R extends net.minecraft.client.renderer.entity.state.EntityRenderState> extends GeoEntityRenderer<T, R> {
    static final DataTicket<Float> YAW = DataTicket.create("yaw", Float.class);
    static <E extends Entity & com.geckolib.animatable.GeoAnimatable> GeoEntityRenderer<E, LivingEntityRenderState> glowing(GeoEntityRenderer<E, LivingEntityRenderState> r) {
        return r.withRenderLayer(AutoGlowingGeoLayer::new);
    }
}
"""


class GeckoLibRenderRulesTest(unittest.TestCase):
    def test_rewrites_and_is_idempotent(self):
        once = port.rewrite(GECKOLIB_SAMPLE, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        for expected in ('import software.bernie.geckolib.animatable.GeoAnimatable;',
                         'import zenocompat.geckolib.constant.dataticket.DataTicket;',
                         'import zenocompat.geckolib.model.DefaultedEntityGeoModel;',
                         'import zenocompat.geckolib.renderer.GeoEntityRenderer;',
                         'import zenocompat.geckolib.renderer.base.GeoRenderState;',
                         'import zenocompat.geckolib.renderer.base.RenderPassInfo;',
                         'import zenocompat.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;',
                         'import zenocompat.client.renderer.entity.state.EntityRenderState;',
                         'import zenocompat.client.renderer.entity.state.LivingEntityRenderState;',
                         'R extends zenocompat.client.renderer.entity.state.EntityRenderState>',
                         'E extends Entity & software.bernie.geckolib.animatable.GeoAnimatable>'):
            self.assertIn(expected, once)
        self.assertNotIn('com.geckolib', once)

    def test_leaves_geckolib_4_alone(self):
        text = ('import software.bernie.geckolib.renderer.GeoEntityRenderer;\n'
                'import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;\n'
                'import software.bernie.geckolib.constant.dataticket.DataTicket;\n'
                'class R extends GeoEntityRenderer<Mob> {}\n')
        self.assertEqual(text, port.rewrite(text, RULES))


class ScopeTest(unittest.TestCase):
    def test_later_lines_win(self):
        with tempfile.TemporaryDirectory() as d:
            path = os.path.join(d, 'scope.txt')
            with open(path, 'w') as f:
                f.write('java a/**\njava !a/b/*.java  # not b\njava a/b/Keep.java\nresources assets/**\n')
            scope = port.Scope(path)
            self.assertTrue(scope.includes('java', 'a/X.java'))
            self.assertTrue(scope.includes('java', 'a/c/d/X.java'))
            self.assertFalse(scope.includes('java', 'a/b/X.java'))
            self.assertTrue(scope.includes('java', 'a/b/Keep.java'))
            self.assertFalse(scope.includes('java', 'z/X.java'))
            self.assertTrue(scope.includes('resources', 'assets/m/x.json'))


class PatchTest(unittest.TestCase):
    BEFORE = '\n'.join(f'line {i}' for i in range(30))

    def test_applies_when_moved_and_fails_when_stale(self):
        after = self.BEFORE.replace('line 10', 'line ten')
        patch = port.make_patch(self.BEFORE, after, 'X.java')
        moved = 'new first\nnew second\n' + self.BEFORE
        self.assertEqual('new first\nnew second\n' + after, port.apply_patch(moved, patch, 'X'))
        with self.assertRaises(port.PortError):
            port.apply_patch(self.BEFORE.replace('line 9', 'line nine'), patch, 'X')


class TagTest(unittest.TestCase):
    def test_mod_entries_become_optional(self):
        conv = port.target_module('converters', 'neoforge-1.21.1')
        out = conv.tag({'values': ['minecraft:stone', 'm:mill', '#c:ingots', '#minecraft:logs',
                                   {'id': 'm:x', 'required': False}]})
        self.assertEqual(['minecraft:stone', {'id': 'm:mill', 'required': False}, {'id': '#c:ingots', 'required': False},
                          '#minecraft:logs', {'id': 'm:x', 'required': False}], out['values'])


class DataPackTest(unittest.TestCase):
    """26.1 data pack files in the 1.21.1 shape. The library's DataConversionTest decodes the same conversions with
    the 1.21.1 codecs."""
    conv = port.target_module('converters', 'neoforge-1.21.1')

    def convert(self, rel, data):
        out = self.conv.data_file(rel, json.loads(json.dumps(data)))
        if out is not None:   # idempotent: converting the output changes nothing
            self.assertEqual(out, self.conv.data_file(rel, json.loads(json.dumps(out))))
        return out

    def test_recipe_ingredients_results_and_conditions(self):
        out = self.convert('data/m/recipe/a.json', {
            'neoforge:conditions': [{'type': 'neoforge:always'}, {'type': 'neoforge:registered', 'value': 'm:x'}],
            'type': 'minecraft:crafting_shaped', 'pattern': ['AB'],
            'key': {'A': '#c:ingots', 'B': ['minecraft:stone', 'minecraft:iron_chain']},
            'result': 'm:out'})
        self.assertEqual([{'type': 'neoforge:true'}, {'type': 'neoforge:item_exists', 'item': 'm:x'}], out['neoforge:conditions'])
        self.assertEqual({'tag': 'c:ingots'}, out['key']['A'])
        self.assertEqual([{'item': 'minecraft:stone'}, {'item': 'minecraft:chain'}], out['key']['B'])
        self.assertEqual({'id': 'm:out'}, out['result'])

    def test_custom_ingredients_anywhere(self):
        out = self.convert('data/m/m_processing/a.json', {'inputs': [{'item': {
            'neoforge:ingredient_type': 'neoforge:components', 'items': 'm:ingot',
            'components': {'m:material': 'c:gold', '!minecraft:damage': {}}}}]})
        self.assertEqual({'type': 'neoforge:components', 'items': 'm:ingot', 'components': {'m:material': 'c:gold'}},
                         out['inputs'][0]['item'])

    def test_recipe_with_vanilla_content_1_21_1_lacks_is_dropped(self):
        self.assertIsNone(self.convert('data/m/recipe/a.json', {
            'type': 'minecraft:crafting_shapeless', 'ingredients': ['minecraft:copper_nugget'], 'result': {'id': 'm:x'}}))

    def test_item_components(self):
        out = self.convert('data/m/loot_table/a.json', {'pools': [{'entries': [
            {'type': 'minecraft:item', 'name': 'minecraft:paper', 'functions': [{'function': 'minecraft:set_components', 'components': {
                'minecraft:custom_model_data': {'floats': [3.0]}, 'minecraft:item_name': {'text': 'x'},
                'minecraft:tooltip_display': {'hide_tooltip': True}, 'minecraft:use_cooldown': {'seconds': 1}}}]},
            {'type': 'minecraft:item', 'name': 'minecraft:resin_clump'}]}]})
        entries = out['pools'][0]['entries']
        self.assertEqual(1, len(entries))
        self.assertEqual({'minecraft:custom_model_data': 3, 'minecraft:item_name': '{"text": "x"}', 'minecraft:hide_tooltip': {}},
                         entries[0]['functions'][0]['components'])

    def test_custom_model_data_color(self):
        out = self.convert('data/m/recipe/a.json', {'type': 'minecraft:crafting_shapeless', 'ingredients': ['minecraft:glass'],
                                                    'result': {'id': 'm:x', 'components': {'minecraft:custom_model_data': {'colors': [3949738]}}}})
        self.assertEqual({'minecraft:custom_model_data': 3949738}, out['result']['components'])

    def test_advancement_icon_and_background(self):
        out = self.convert('data/m/advancement/a.json', {'display': {'icon': 'minecraft:stone', 'background': 'm:block/x'}})
        self.assertEqual({'id': 'minecraft:stone'}, out['display']['icon'])
        self.assertEqual('m:textures/block/x.png', out['display']['background'])

    def test_registries_1_21_1_lacks_are_dropped(self):
        self.assertIsNone(self.convert('data/m/timeline/a.json', {}))
        self.assertIsNone(self.convert('data/m/tags/timeline/a.json', {'values': []}))
        out = self.convert('data/m/tags/block/a.json', {'values': ['#minecraft:bars', 'minecraft:stone']})
        self.assertEqual([{'id': '#minecraft:bars', 'required': False}, 'minecraft:stone'], out['values'])

    def test_features(self):
        cf = 'data/m/worldgen/configured_feature/a.json'
        state = {'Name': 'minecraft:stone'}
        config = {'state': state, 'can_place_on': {'type': 'minecraft:solid'}}
        for kind in ('block_blob', 'spike', 'fallen_tree'):
            self.assertEqual({'type': f'zenocompat:{kind}', 'config': config},
                             self.convert(cf, {'type': f'minecraft:{kind}', 'config': dict(config)}))
        simple = {'type': 'minecraft:simple_state_provider', 'state': state}
        disk = self.convert(cf, {'type': 'minecraft:disk', 'config': {'state_provider': simple}})
        self.assertEqual({'fallback': simple, 'rules': []}, disk['config']['state_provider'])
        tree = self.convert(cf, {'type': 'minecraft:tree', 'config': {'below_trunk_provider': simple}})['config']
        self.assertEqual((simple, True), (tree['dirt_provider'], tree['force_dirt']))

    def test_router_surface_level(self):
        settings = {'noise': {'min_y': -64, 'height': 384}, 'noise_router': {'preliminary_surface_level': 64.0}}
        router = self.convert('data/m/worldgen/noise_settings/a.json', settings)['noise_router']
        density = router['initial_density_without_jaggedness']
        self.assertNotIn('preliminary_surface_level', router)
        gradient = density['argument2']   # height - y + threshold
        self.assertEqual((64.0, -64, 320), (density['argument1'], gradient['from_y'], gradient['to_y']))
        self.assertEqual((0.390625 + 64, 0.390625 - 320), (gradient['from_value'], gradient['to_value']))
        found = self.convert('data/m/worldgen/noise_settings/b.json', {'noise_router': {'preliminary_surface_level': {
            'type': 'minecraft:find_top_surface', 'density': 'm:d', 'upper_bound': 0, 'lower_bound': 0, 'cell_height': 8}}})
        self.assertEqual({'type': 'minecraft:add', 'argument1': 0.390625, 'argument2': 'm:d'},
                         found['noise_router']['initial_density_without_jaggedness'])


class NbtTest(unittest.TestCase):
    conv = port.target_module('converters', 'neoforge-1.21.1')

    def test_round_trip_and_template(self):
        c = self.conv
        T = c.Tag
        root = {'DataVersion': T(c.INT, 4790), 'palette': T(c.LIST, (c.COMPOUND, [
            T(c.COMPOUND, {'Name': T(c.STRING, 'minecraft:iron_chain')})])),
            'longs': T(c.LONG_ARRAY, [1, -2]), 'empty': T(c.LIST, (c.END, [])),
            'entities': T(c.LIST, (c.COMPOUND, [T(c.COMPOUND, {'nbt': T(c.COMPOUND, {
                'equipment': T(c.COMPOUND, {'offhand': T(c.COMPOUND, {'id': T(c.STRING, 'minecraft:shield')})}),
                'CustomName': T(c.STRING, 'Bob')})})]))}
        raw = c.write_nbt('', root)
        self.assertEqual(('', root), c.read_nbt(raw))
        _, out = c.read_nbt(c.structure_template(raw))
        self.assertEqual(3955, out['DataVersion'].value)
        self.assertEqual({'minecraft:chain'}, c.template_blocks(c.structure_template(raw)))
        entity = out['entities'].value[1][0].value['nbt'].value
        self.assertEqual('minecraft:shield', entity['HandItems'].value[1][1].value['id'].value)
        self.assertEqual(4, len(entity['ArmorItems'].value[1]))
        self.assertEqual('"Bob"', entity['CustomName'].value)


EQUIPMENT = '''import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.ItemUseAnimation;

class Gear extends Item {
    static final Object A = ITEMS.registerItem("a", Gear::new, p -> p.stacksTo(1).rarity(Rarity.EPIC).enchantable(15)
            .component(DataComponents.WEAPON, new Weapon(0, 0.0F)).component(DataComponents.USE_EFFECTS, new UseEffects(true, false, 0.6F)));
    static final Object B = ITEMS.registerItem("b", Gear::new, p -> p.stacksTo(1).humanoidArmor(material, ArmorType.HELMET));
    static final Object C = new DustParticleOptions(color(v) & 0xFFFFFF, 0.9F);
    static final Object D = ItemTags.REPAIRS_LEATHER_ARMOR;

    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        var e = stack.get(DataComponents.EQUIPPABLE);
        if (player.getCooldowns().isOnCooldown(stack)) return ItemUseAnimation.TRIDENT;
        player.getCooldowns().addCooldown(stack, 10);
        return ItemUseAnimation.BOW;
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {}

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTime) {
        return super.releaseUsing(stack, level, entity, remainingTime);
    }
}
'''


class EquipmentRuleTest(unittest.TestCase):
    def test_rewrites_and_is_idempotent(self):
        once = port.rewrite(EQUIPMENT, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        for expected in ('import zenocompat.item.equipment.ArmorType;', 'import net.minecraft.world.item.UseAnim;',
                         'p -> zenocompat.item.ItemProps.withUseEffects(zenocompat.item.ItemProps.withWeapon('
                         'zenocompat.item.ItemProps.withEnchantable(p.stacksTo(1).rarity(Rarity.EPIC), 15), new Weapon(0, 0.0F)), '
                         'new UseEffects(true, false, 0.6F))',
                         'p -> zenocompat.item.ItemProps.withHumanoidArmor(p.stacksTo(1), material, ArmorType.HELMET)',
                         'new DustParticleOptions(net.minecraft.world.phys.Vec3.fromRGB24(color(v) & 0xFFFFFF).toVector3f(), 0.9F)',
                         'zenocompat.item.equipment.ArmorMaterial.REPAIRS_LEATHER_ARMOR',
                         'var e = zenocompat.item.equipment.Equippable.of(stack);',
                         'isOnCooldown(stack.getItem())) return UseAnim.SPEAR;', 'addCooldown(stack.getItem(), 10);',
                         'public UseAnim getUseAnimation(', 'public void hurtEnemyItem(ItemStack',
                         'public boolean releaseUsingItem(ItemStack', 'return super.releaseUsingItem(stack'):
            self.assertIn(expected, once)

WORLD_SAMPLE = """package a;

import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class Deposits extends SavedData {
    public static final SavedDataType<Deposits> TYPE = new SavedDataType<>(Mod.id("d"), Deposits::new, CODEC);

    static Deposits of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    long key(BlockPos at, ChunkPos chunk) {
        ChunkPos here = ChunkPos.containing(at);
        for (ItemStack stack : player.getInventory()) count++;
        return ChunkPos.pack(here.x() + chunk.z(), 0) + here.pack();
    }
}

class Lamp extends HorizontalDirectionalBlock {
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        ticks.scheduleTick(pos, this, 2);
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return 0;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }
}
"""


class WorldRulesTest(unittest.TestCase):
    def test_rewrites_and_is_idempotent(self):
        once = port.rewrite(WORLD_SAMPLE, RULES)
        self.assertEqual(once, port.rewrite(once, RULES))
        for expected in ('extends zenocompat.saveddata.ZSavedData', 'import zenocompat.saveddata.SavedDataType;',
                         'zenocompat.saveddata.SavedDataType.computeIfAbsent(level.getDataStorage(), TYPE)',
                         'ChunkPos here = new ChunkPos(at);', 'ChunkPos.asLong(here.x + chunk.z, 0) + here.toLong()',
                         'zenocompat.ZContainers.stacks(player.getInventory())',
                         'BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, '
                         'net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos neighborPos) { '
                         'net.minecraft.world.level.LevelAccessor ticks = level; RandomSource random = level.getRandom();',
                         'super.updateShape(state, direction, neighborState, level, pos, neighborPos)',
                         'getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) { Direction direction = null;',
                         'propagatesSkylightDown(BlockState state, net.minecraft.world.level.BlockGetter skylightLevel'):
            self.assertIn(expected, once)


class VersionRenamedIdsTest(unittest.TestCase):
    def test_version_table_joins_the_targets_before_absent_ids_drop(self):
        conv = port.target_module('converters', 'neoforge-1.21.1')
        with tempfile.TemporaryDirectory() as tmp:
            path = os.path.join(tmp, 'convert.py')
            with open(path, 'w', encoding='utf-8') as f:
                f.write("RENAMED_IDS = {'minecraft:copper_nugget': 'minecraft:iron_nugget'}\n"
                        "VANILLA_SHAPED_RECIPES = {'m:blueprint_shaped'}\n"
                        "def convert(rel, data):\n    return data\n")
            own = port.load_module(path, 'version_convert_test')
            port.apply_version_tables(conv, own)
        self.assertEqual('minecraft:iron_nugget', conv.RENAMED_IDS['minecraft:copper_nugget'])
        self.assertEqual('minecraft:chain', conv.RENAMED_IDS['minecraft:iron_chain'])
        out = conv.data_file('data/m/recipe/a.json', {
            'type': 'minecraft:crafting_shapeless', 'ingredients': ['minecraft:copper_nugget'], 'result': 'm:out'})
        self.assertEqual([{'item': 'minecraft:iron_nugget'}], out['ingredients'])
        shaped = conv.data_file('data/m/recipe/b.json', {'type': 'm:blueprint_shaped', 'pattern': ['A'], 'key': {'A': 'minecraft:stone'},
                                                       'result': 'm:out', 'blueprint': 'x'})
        self.assertEqual({'item': 'minecraft:stone'}, shaped['key']['A'])
        self.assertEqual({'id': 'm:out'}, shaped['result'])



class RenderTypeTest(unittest.TestCase):
    """Block models get the render type 26.1 picks from their textures' alpha."""

    @staticmethod
    def png(alphas, size=2):
        import struct, zlib
        rows = b''.join(b'\x00' + b''.join(bytes([200, 200, 200, a]) for a in alphas[y * size:(y + 1) * size]) for y in range(size))
        def chunk(kind, body):
            return struct.pack('>I', len(body)) + kind + body + struct.pack('>I', zlib.crc32(kind + body))
        return (b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', size, size, 8, 6, 0, 0, 0))
                + chunk(b'IDAT', zlib.compress(rows)) + chunk(b'IEND', b''))

    def test_layers_from_alpha(self):
        rt = port.target_module('converters', 'neoforge-1.21.1')._sibling('render_types')
        with tempfile.TemporaryDirectory() as out:
            tex = os.path.join(out, 'assets', 'm', 'textures', 'block')
            models = os.path.join(out, 'assets', 'm', 'models', 'block')
            os.makedirs(tex)
            os.makedirs(models)
            for name, alphas in (('solid', [255] * 4), ('holes', [255, 0, 255, 255]), ('glass', [255, 120, 255, 0])):
                with open(os.path.join(tex, name + '.png'), 'wb') as f:
                    f.write(self.png(alphas))
            cube = {'elements': [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {'north': {'texture': '#all'}}}]}
            files = {
                'template': cube,
                'stone': {'parent': 'm:block/template', 'textures': {'all': 'm:block/solid'}},
                'plant': {'parent': 'm:block/template', 'textures': {'all': 'm:block/holes'}},
                'glass': {'parent': 'm:block/template', 'textures': {'all': 'm:block/glass'}},
                'named': {'parent': 'm:block/template', 'textures': {'all': 'm:block/glass'}, 'render_type': 'minecraft:cutout'},
                # only the opaque top half of the holes texture is used
                'half': {'elements': [{'from': [0, 0, 0], 'to': [16, 16, 16],
                                       'faces': {'north': {'texture': 'm:block/holes', 'uv': [0, 8, 16, 16]}}}]},
            }
            for name, data in files.items():
                with open(os.path.join(models, name + '.json'), 'w') as f:
                    json.dump(data, f)
            rt.apply(out, None)
            def layer(name):
                with open(os.path.join(models, name + '.json')) as f:
                    return json.load(f).get('render_type')
            self.assertIsNone(layer('stone'))
            self.assertEqual('minecraft:cutout', layer('plant'))
            self.assertEqual('minecraft:translucent', layer('glass'))
            self.assertEqual('minecraft:cutout', layer('named'))
            self.assertIsNone(layer('half'))
            self.assertIsNone(layer('template'))

if __name__ == '__main__':
    unittest.main()
