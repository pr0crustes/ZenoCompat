"""26.1 -> NeoForge 1.21.1 source rules. Each rule is (regex, replacement), applied in order with re.MULTILINE.
Targets in the zenocompat packages are implemented by ZenoCompat's neoforge-1.21.1 project; everything else maps to
1.21.1's own names. A rule must be idempotent: running the rewrite twice changes nothing the second time."""

import re

# Vanilla entity classes whose package differs between 26.1 and 1.21.1 (from the two Minecraft jars):
# class -> (26.1 package, 1.21.1 package), relative to net.minecraft.world.entity.
ENTITY_MOVES = {
    'AbstractArrow': ('projectile.arrow', 'projectile'),
    'AbstractChestedHorse': ('animal.equine', 'animal.horse'),
    'AbstractFish': ('animal.fish', 'animal'),
    'AbstractGolem': ('animal.golem', 'animal'),
    'AbstractHorse': ('animal.equine', 'animal.horse'),
    'AbstractHurtingProjectile': ('projectile.hurtingprojectile', 'projectile'),
    'AbstractIllager': ('monster.illager', 'monster'),
    'AbstractMinecart': ('vehicle.minecart', 'vehicle'),
    'AbstractMinecartContainer': ('vehicle.minecart', 'vehicle'),
    'AbstractSchoolingFish': ('animal.fish', 'animal'),
    'AbstractSkeleton': ('monster.skeleton', 'monster'),
    'AbstractVillager': ('npc.villager', 'npc'),
    'AbstractWindCharge': ('projectile.hurtingprojectile.windcharge', 'projectile.windcharge'),
    'Arrow': ('projectile.arrow', 'projectile'),
    'Bee': ('animal.bee', 'animal'),
    'Boat': ('vehicle.boat', 'vehicle'),
    'Bogged': ('monster.skeleton', 'monster'),
    'BreezeWindCharge': ('projectile.hurtingprojectile.windcharge', 'projectile.windcharge'),
    'Cat': ('animal.feline', 'animal'),
    'CatVariant': ('animal.feline', 'animal'),
    'CaveSpider': ('monster.spider', 'monster'),
    'ChestBoat': ('vehicle.boat', 'vehicle'),
    'Chicken': ('animal.chicken', 'animal'),
    'Cod': ('animal.fish', 'animal'),
    'Cow': ('animal.cow', 'animal'),
    'Dolphin': ('animal.dolphin', 'animal'),
    'Donkey': ('animal.equine', 'animal.horse'),
    'DragonFireball': ('projectile.hurtingprojectile', 'projectile'),
    'Drowned': ('monster.zombie', 'monster'),
    'EnderDragonPart': ('boss.enderdragon', 'boss'),
    'Evoker': ('monster.illager', 'monster'),
    'Fireball': ('projectile.hurtingprojectile', 'projectile'),
    'Fox': ('animal.fox', 'animal'),
    'FrogVariant': ('animal.frog', 'animal'),
    'GlowSquid': ('animal.squid', ''),
    'Horse': ('animal.equine', 'animal.horse'),
    'Husk': ('monster.zombie', 'monster'),
    'Illusioner': ('monster.illager', 'monster'),
    'IronGolem': ('animal.golem', 'animal'),
    'LargeFireball': ('projectile.hurtingprojectile', 'projectile'),
    'Llama': ('animal.equine', 'animal.horse'),
    'Markings': ('animal.equine', 'animal.horse'),
    'Minecart': ('vehicle.minecart', 'vehicle'),
    'MinecartChest': ('vehicle.minecart', 'vehicle'),
    'MinecartCommandBlock': ('vehicle.minecart', 'vehicle'),
    'MinecartFurnace': ('vehicle.minecart', 'vehicle'),
    'MinecartHopper': ('vehicle.minecart', 'vehicle'),
    'MinecartSpawner': ('vehicle.minecart', 'vehicle'),
    'MinecartTNT': ('vehicle.minecart', 'vehicle'),
    'Mule': ('animal.equine', 'animal.horse'),
    'MushroomCow': ('animal.cow', 'animal'),
    'Ocelot': ('animal.feline', 'animal'),
    'Painting': ('decoration.painting', 'decoration'),
    'PaintingVariant': ('decoration.painting', 'decoration'),
    'PaintingVariants': ('decoration.painting', 'decoration'),
    'Panda': ('animal.panda', 'animal'),
    'Parrot': ('animal.parrot', 'animal'),
    'Pig': ('animal.pig', 'animal'),
    'Pillager': ('monster.illager', 'monster'),
    'PolarBear': ('animal.polarbear', 'animal'),
    'Pufferfish': ('animal.fish', 'animal'),
    'Rabbit': ('animal.rabbit', 'animal'),
    'Salmon': ('animal.fish', 'animal'),
    'Sheep': ('animal.sheep', 'animal'),
    'ShoulderRidingEntity': ('animal.parrot', 'animal'),
    'Skeleton': ('monster.skeleton', 'monster'),
    'SkeletonHorse': ('animal.equine', 'animal.horse'),
    'SkeletonTrapGoal': ('animal.equine', 'animal.horse'),
    'SmallFireball': ('projectile.hurtingprojectile', 'projectile'),
    'SnowGolem': ('animal.golem', 'animal'),
    'Snowball': ('projectile.throwableitemprojectile', 'projectile'),
    'SpectralArrow': ('projectile.arrow', 'projectile'),
    'SpellcasterIllager': ('monster.illager', 'monster'),
    'Spider': ('monster.spider', 'monster'),
    'Squid': ('animal.squid', 'animal'),
    'Stray': ('monster.skeleton', 'monster'),
    'ThrowableItemProjectile': ('projectile.throwableitemprojectile', 'projectile'),
    'ThrownEgg': ('projectile.throwableitemprojectile', 'projectile'),
    'ThrownEnderpearl': ('projectile.throwableitemprojectile', 'projectile'),
    'ThrownExperienceBottle': ('projectile.throwableitemprojectile', 'projectile'),
    'ThrownTrident': ('projectile.arrow', 'projectile'),
    'TraderLlama': ('animal.equine', 'animal.horse'),
    'TropicalFish': ('animal.fish', 'animal'),
    'Turtle': ('animal.turtle', 'animal'),
    'Variant': ('animal.equine', 'animal.horse'),
    'Villager': ('npc.villager', 'npc'),
    'VillagerData': ('npc.villager', 'npc'),
    'VillagerDataHolder': ('npc.villager', 'npc'),
    'VillagerProfession': ('npc.villager', 'npc'),
    'VillagerType': ('npc.villager', 'npc'),
    'Vindicator': ('monster.illager', 'monster'),
    'WanderingTrader': ('npc.wanderingtrader', 'npc'),
    'WanderingTraderSpawner': ('npc.wanderingtrader', 'npc'),
    'WaterAnimal': ('animal.fish', 'animal'),
    'WindCharge': ('projectile.hurtingprojectile.windcharge', 'projectile.windcharge'),
    'WitherSkeleton': ('monster.skeleton', 'monster'),
    'WitherSkull': ('projectile.hurtingprojectile', 'projectile'),
    'Wolf': ('animal.wolf', 'animal'),
    'WolfVariant': ('animal.wolf', 'animal'),
    'WolfVariants': ('animal.wolf', 'animal'),
    'Zombie': ('monster.zombie', 'monster'),
    'ZombieHorse': ('animal.equine', 'animal.horse'),
    'ZombieVillager': ('monster.zombie', 'monster'),
    'ZombifiedPiglin': ('monster.zombie', 'monster'),
}

# A receiver expression: a.b().c
RECV = r'((?:\w+(?:\(\))?\.)*\w+(?:\(\))?)'

MOB_EFFECTS = {'SLOWNESS': 'MOVEMENT_SLOWDOWN', 'SPEED': 'MOVEMENT_SPEED', 'HASTE': 'DIG_SPEED',
               'MINING_FATIGUE': 'DIG_SLOWDOWN', 'STRENGTH': 'DAMAGE_BOOST', 'INSTANT_HEALTH': 'HEAL',
               'INSTANT_DAMAGE': 'HARM', 'JUMP_BOOST': 'JUMP', 'NAUSEA': 'CONFUSION', 'RESISTANCE': 'DAMAGE_RESISTANCE'}


def _register(m, helper, method):
    """DeferredRegister.Items/Blocks#registerItem/registerBlock -> ZReg; event methods of the same name (capabilities,
    client extensions) are left alone: their receiver is an event."""
    receiver = m.group(1)
    last = receiver.split('.')[-1].replace('()', '')
    if last == 'ZCaps' or last in ('event', 'e', 'ev') or last.endswith('Event') or last.endswith('event'):
        return f'{receiver}.{method}('
    return f'zenocompat.ZReg.{helper}({receiver}, '

# Call arguments with up to three levels of nested parentheses.
ARGS = r'(?:[^()]|\((?:[^()]|\((?:[^()]|\([^()]*\))*\))*\))*'
# A call chain used as a receiver: p.stacksTo(1).rarity(Rarity.EPIC) (not after `new`).
CHAIN = r'((?<![\w.])(?<!new )\w+(?:\(' + ARGS + r'\))?(?:\s*\.\s*\w+(?:\(' + ARGS + r'\))?)*)'
COMPONENT_PROPS = {'EQUIPPABLE': 'withEquippable', 'USE_EFFECTS': 'withUseEffects', 'WEAPON': 'withWeapon',
                   'CONSUMABLE': 'withConsumable'}
# Item properties 1.21.1 cannot hold: p.x().humanoidArmor(m, t) -> ItemProps.withHumanoidArmor(p.x(), m, t), and the same
# for enchantable(..), repairable(..), food(..) (26.1 adds a consumable), the tool methods (sword(material, ..) and the
# like) and the equippable, use effects, weapon and consumable components.
PROPS = (CHAIN + r'\s*\.(?:(humanoidArmor|enchantable|repairable|food|sword|pickaxe|axe|shovel|hoe|equippable|equippableUnswappable)\(|component\(\s*'
         r'(?:net\.minecraft\.core\.component\.)?DataComponents\.(EQUIPPABLE|USE_EFFECTS|WEAPON|CONSUMABLE),\s*)')


def _props(m):
    """Rewrites the receiver too, so a chain of several such calls is done in one pass (idempotence)."""
    method = 'with' + m.group(2)[0].upper() + m.group(2)[1:] if m.group(2) else COMPONENT_PROPS[m.group(3)]
    return 'zenocompat.item.ItemProps.' + method + '(' + re.sub(PROPS, _props, m.group(1), flags=re.M) + ', '


def _base(cls, target):
    """`class X extends Cls` (with or without type parameters on X) -> the zenocompat base."""
    return (r'(\bclass\s+\w+(?:<[^>{]*>)?\s+)extends ' + cls + r'\b', r'\1extends ' + target)


# ================================================================ GeckoLib 5 render-state renderers
# GeckoLib 5's entity renderer, render state data (tickets), render pass, glow layer and defaulted entity model, on the
# zenocompat.geckolib types that implement them over GeckoLib 4. They
# run before the catch-all com.geckolib -> software.bernie.geckolib rule below; GeckoLib 4's own names are left alone.
GECKOLIB_RENDER_RULES = [
    (r'\bcom\.geckolib\.renderer\.(GeoEntityRenderer|GeoBlockRenderer)\b', r'zenocompat.geckolib.renderer.\1'),
    (r'\bcom\.geckolib\.renderer\.base\.(GeoRenderState|GeoRenderer|RenderPassInfo|BoneSnapshots)\b', r'zenocompat.geckolib.renderer.base.\1'),
    (r'\bcom\.geckolib\.animation\.state\.BoneSnapshot\b', 'zenocompat.geckolib.renderer.base.BoneSnapshot'),
    # GeckoLib 4 draws with the light it is given: a state's lightCoords is what the library's renderers pass on
    (r'\n[ \t]*\w+\.addGeckolibData\((?:\w+\.)*DataTickets\.PACKED_LIGHT, \w+\.lightCoords\);', ''),
    (r'\bcom\.geckolib\.renderer\.layer\.GeoRenderLayer\b', 'zenocompat.geckolib.renderer.layer.GeoRenderLayer'),
    (r'\bcom\.geckolib\.renderer\.layer\.builtin\.AutoGlowingGeoLayer\b', 'zenocompat.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer'),
    (r'\bcom\.geckolib\.constant\.dataticket\.DataTicket\b', 'zenocompat.geckolib.constant.dataticket.DataTicket'),
    (r'\bcom\.geckolib\.model\.DefaultedEntityGeoModel\b', 'zenocompat.geckolib.model.DefaultedEntityGeoModel'),
    # GeckoLib 5's living renderers use 26.1's living entity render state.
    (r'\bnet\.minecraft\.client\.renderer\.entity\.state\.LivingEntityRenderState\b',
     'zenocompat.client.renderer.entity.state.LivingEntityRenderState'),
]

RULES = [
    # ---- names and packages
    (r'\bnet\.neoforged\.neoforge\.transfer\.', 'zenocompat.transfer.'),
    (r'\bnet\.minecraft\.world\.level\.storage\.(ValueInput|ValueOutput|TagValueOutput|TagValueInput)\b', r'zenocompat.storage.\1'),
    (r'\bnet\.minecraft\.util\.ProblemReporter\b', 'zenocompat.storage.ProblemReporter'),
    (r'\bnet\.minecraft\.core\.component\.DataComponentGetter\b', 'zenocompat.storage.DataComponentGetter'),
    (r'\bnet\.minecraft\.resources\.Identifier\b', 'net.minecraft.resources.ResourceLocation'),
    (r'(?<![\w.])Identifier\b', 'ResourceLocation'),
    (r'\.identifier\(\)', '.location()'),
    (r'\bnet\.minecraft\.world\.item\.ItemStackTemplate\b', 'zenocompat.item.ItemStackTemplate'),
    (r'\bnet\.neoforged\.neoforge\.fluids\.FluidStackTemplate\b', 'zenocompat.item.FluidStackTemplate'),
    (r'\bnet\.minecraft\.client\.gui\.GuiGraphicsExtractor\b', 'zenocompat.client.GuiGraphicsExtractor'),
    (r'\bnet\.minecraft\.client\.input\.MouseButtonEvent\b', 'zenocompat.client.MouseButtonEvent'),
    (r'\bnet\.minecraft\.world\.item\.component\.TooltipDisplay\b', 'zenocompat.TooltipDisplay'),
    (r'\bnet\.minecraft\.world\.level\.redstone\.Orientation\b', 'zenocompat.Orientation'),
    (r'\bnet\.minecraft\.world\.level\.block\.entity\.FuelValues\b', 'zenocompat.FuelValues'),
    (r'\bnet\.minecraft\.world\.entity\.(InsideBlockEffectApplier|InsideBlockEffectType)\b', r'zenocompat.entity.\1'),
    (r'^import net\.minecraft\.util\.ARGB;$', 'import net.minecraft.util.FastColor;'),
    (r'(?<![\w.])ARGB\.', 'FastColor.ARGB32.'),
    (r'\bFastColor\.ARGB32\.srgbLerp\(', 'FastColor.ARGB32.lerp('),
    (r'\bFastColor\.ARGB32\.scaleRGB\(', 'zenocompat.ZColors.scaleRGB('),
    (r'\bByteBufferBuilder\.exactlySized\(', 'new ByteBufferBuilder('),

    # ---- registration (26.1 shapes through helpers)
    # item capabilities first: ZCaps also exposes ours on NeoForge's item capabilities (only capability registrations;
    # other events' registerItem, such as the client extensions', stay)
    (r'\bevent\.registerItem\((?=\s*(?:[\w.]*Capabilit\w*\.|[\w.]*_ITEM\b|[\w.]*\.ITEM\b))', 'zenocompat.caps.ZCaps.registerItem(event, '),
    (RECV + r'\.registerItem\(', lambda m: _register(m, 'item', 'registerItem')),
    (RECV + r'\.<(\w+)>registerItem\(', r'zenocompat.ZReg.<\2>item(\1, '),
    (RECV + r'\.registerBlock\(', lambda m: _register(m, 'block', 'registerBlock')),
    (r'p -> p\.useBlockDescriptionPrefix\(\)', 'zenocompat.ZReg::blockItem'),
    (r'new (?:net\.minecraft\.world\.level\.block\.entity\.)?BlockEntityType<>\(', 'zenocompat.ZReg.blockEntityType('),
    (r'\bDeferredRegister\.Entities\b', 'zenocompat.entity.EntityRegister'),
    (r'\bDeferredRegister\.createEntities\(', 'zenocompat.entity.EntityRegister.create('),
    (r'\b(BuiltInRegistries\.\w+)\.getValue\(', r'\1.get('),

    # ---- players, levels, positions
    (RECV + r'\.sendOverlayMessage\(', r'zenocompat.ZPlayers.overlay(\1, '),
    (RECV + r'\.preventsBlockDrops\(\)', r'zenocompat.ZPlayers.preventsBlockDrops(\1)'),
    (r'\.getUnitVec3i\(\)', '.getNormal()'),
    # 26.1 passes an Orientation (null from our code) as a third argument
    (r'\.updateNeighborsAt\(([^,()]+),\s*((?:[^(),]|\((?:[^()]|\([^()]*\))*\))+),\s*(?:[^(),]|\([^()]*\))+\)', r'.updateNeighborsAt(\1, \2)'),
    (r'\.getMinY\(\)', '.getMinBuildHeight()'),
    (RECV + r'\.getMaxY\(\)', r'(\1.getMaxBuildHeight() - 1)'),
    (r'\.snapTo\(', '.moveTo('),

    # ---- bases carrying the 26.1 hook shapes
    _base('BlockEntity', 'zenocompat.ZBlockEntity'),
    _base('Block', 'zenocompat.ZBlock'),
    _base('Item', 'zenocompat.ZItem'),
    _base('BlockItem', 'zenocompat.ZBlockItem'),
    _base('BaseEntityBlock', 'zenocompat.ZEntityBlock'),
    _base('HorizontalDirectionalBlock', 'zenocompat.ZHorizontalDirectionalBlock'),
    _base('AbstractContainerMenu', 'zenocompat.ZContainerMenu'),
    _base('AbstractContainerScreen', 'zenocompat.client.ZContainerScreen'),
    _base('Monster', 'zenocompat.entity.ZMonster'),
    _base('MobEffect', 'zenocompat.entity.ZMobEffect'),

    # ---- hooks whose 1.21.1 namesakes return other types
    (r'\bInteractionResult use\(Level\b', 'InteractionResult useItem(Level'),
    (r'\bsuper\.use\(level, player, hand\)', 'super.useItem(level, player, hand)'),
    (r'\bInteractionResult useItemOn\(', 'InteractionResult useItemOnBlock('),
    (r'\bsuper\.useItemOn\(', 'super.useItemOnBlock('),
    (r'\bInteractionResult\.TRY_WITH_EMPTY_HAND\b', 'zenocompat.ItemResults.TRY_WITH_EMPTY_HAND'),


    # ---- equipment and item use (26.1 components that 1.21.1 keeps in item classes; zenocompat.item.ItemProps)
    (r'\bnet\.minecraft\.world\.item\.equipment\.(ArmorMaterial|ArmorType|EquipmentAsset|EquipmentAssets|Equippable)\b', r'zenocompat.item.equipment.\1'),
    (r'\bnet\.minecraft\.world\.item\.component\.(UseEffects|Weapon)\b', r'zenocompat.item.component.\1'),
    (r'\bItemTags\.(REPAIRS_\w+_(?:ARMOR|HELMET))\b', r'zenocompat.item.equipment.ArmorMaterial.\1'),
    (PROPS, _props),
    (CHAIN + r'\.get\(\s*(?:net\.minecraft\.core\.component\.)?DataComponents\.EQUIPPABLE\)', r'zenocompat.item.equipment.Equippable.of(\1)'),
    (CHAIN + r'\.has\(\s*(?:net\.minecraft\.core\.component\.)?DataComponents\.EQUIPPABLE\)', r'(zenocompat.item.equipment.Equippable.of(\1) != null)'),
    (r'\bnet\.minecraft\.world\.item\.ItemUseAnimation\b', 'net.minecraft.world.item.UseAnim'),
    (r'\bItemUseAnimation\.SPEAR\b', 'UseAnim.NONE'),  # 26.1's spear thrust has no 1.21.1 animation
    (r'\bItemUseAnimation\.TRIDENT\b', 'UseAnim.SPEAR'),
    (r'\bItemUseAnimation\.BUNDLE\b', 'UseAnim.NONE'),
    (r'\bItemUseAnimation\b', 'UseAnim'),
    # hooks whose 1.21.1 namesakes have other return types (zenocompat.ZItem / ZArmorItem)
    (r'\bpublic void hurtEnemy\(\s*ItemStack\b', 'public void hurtEnemyItem(ItemStack'),
    (r'\bsuper\.hurtEnemy\(', 'super.hurtEnemyItem('),
    (r'\bpublic boolean releaseUsing\(\s*ItemStack\b', 'public boolean releaseUsingItem(ItemStack'),
    (r'\bsuper\.releaseUsing\(', 'super.releaseUsingItem('),
    # cooldowns are per item on 1.21.1 (26.1 takes the stack for its cooldown group)
    (r'\.getCooldowns\(\)\.(isOnCooldown|addCooldown)\(new (?:net\.minecraft\.world\.item\.)?ItemStack\(((?:\w+\.)*\w+(?:\((?:[^()]|\([^()]*\))*\)(?:\.\w+\(\))*)?)\)', r'.getCooldowns().\1(\2'),
    (r'\.getCooldowns\(\)\.(isOnCooldown|addCooldown)\((\w+(?:\.(?!getItem\(\))\w+\(\w*\))?)(?=\s*[,)])', r'.getCooldowns().\1(\2.getItem()'),
    # dust particles take an RGB int on 26.1, a color vector on 1.21.1
    (r'\bnew ((?:net\.minecraft\.core\.particles\.)?)DustParticleOptions\((?!net\.minecraft\.world\.phys\.Vec3\.fromRGB24\()((?:[^(),]|\((?:[^()]|\([^()]*\))*\))+),',
     r'new \1DustParticleOptions(net.minecraft.world.phys.Vec3.fromRGB24(\2).toVector3f(),'),

    # ---- 26.1 item and ingredient methods
    # compute(attribute, base, slot) only counts that attribute's modifiers (1.21.1's compute(base, slot) sums them all)
    (r'(?<![\w.])' + RECV + r'\.getAttributeModifiers\(\)\.compute\(', r'zenocompat.item.Stacks.computeAttribute(\1.getAttributeModifiers(), '),
    # item.releaseUsing returns a boolean and item.inventoryTick takes the slot (server side): calls on a plain Item
    (r'(?<![\w.])(\w+)\.getItem\(\)\.releaseUsing\(\s*\1\s*,', r'zenocompat.item.Stacks.releaseUsing(\1,'),
    (r'(?<![\w.])(\w+)\.getItem\(\)\.inventoryTick\(\s*\1\s*,', r'zenocompat.item.Stacks.inventoryTick(\1,'),

    # ---- entities
    # entityInside: 1.21.1 has no effect applier nor precise flag; the body gets an applier that acts at once.
    (r'(\bvoid entityInside\(\s*BlockState \w+,\s*Level \w+,\s*BlockPos \w+,\s*Entity (\w+)),\s*InsideBlockEffectApplier (\w+),'
     r'\s*boolean (\w+)\)(\s*\{)',
     r'\1)\5 zenocompat.entity.InsideBlockEffectApplier \3 = zenocompat.entity.InsideBlockEffectApplier.immediate(\2); boolean \4 = true;'),
    (r'\bsuper\.entityInside\((\s*[^,()]+,\s*[^,()]+,\s*[^,()]+,\s*[^,()]+),\s*[^,()]+,\s*[^,()]+\)', r'super.entityInside(\1)'),
    (r'\.notInPeaceful\(\)', ''),  # 1.21.1 monsters leave a peaceful world by themselves
    (r'\bnet\.minecraft\.world\.entity\.EntitySpawnReason\b', 'net.minecraft.world.entity.MobSpawnType'),
    (r'\bEntitySpawnReason\b', 'MobSpawnType'),
    (r'\bMobEffects\.(' + '|'.join(MOB_EFFECTS) + r')\b', lambda m: 'MobEffects.' + MOB_EFFECTS[m.group(1)]),
    (r'(?<!super)\.hurtServer\(\s*(?:[^,()]|\([^()]*\))+,\s*', '.hurt('),

    # ---- fuels: 1.21.1 burn times are global (zenocompat.FuelValues); getBurnTime takes no values argument
    (r'\.getBurnTime\(([^,()]*),\s*(?:[^(),]|\((?:[^()]|\([^()]*\))*\))+\)', r'.getBurnTime(\1)'),
    (RECV + r'\.fuelValues\(\)', r'zenocompat.FuelValues.of(\1)'),

    # ---- recipes
    (r'\bSizedIngredient\.NESTED_CODEC\b', 'zenocompat.RecipeCodecs.SIZED_INGREDIENT'),
    (r'\bSizedFluidIngredient\.CODEC\b', 'zenocompat.RecipeCodecs.SIZED_FLUID_INGREDIENT'),

    # ---- capabilities: transactional holders (on 26.1 they are NeoForge's)
    (r'\bevent\.registerBlockEntity\((?:net\.neoforged\.neoforge\.capabilities\.)?Capabilities\.(Item|Fluid|Energy)\.BLOCK,',
     r'zenocompat.caps.ZCaps.registerBlockEntity(event, zenocompat.caps.ZCaps.\1.BLOCK,'),
    (r'(?:(?<![\w.])|\bnet\.neoforged\.neoforge\.capabilities\.)Capabilities\.(Item|Fluid|Energy)\.(BLOCK|ITEM)\b', r'zenocompat.caps.ZCaps.\1.\2'),

    # ---- GeckoLib 5 (com.geckolib) -> GeckoLib 4 (software.bernie.geckolib)
    (r'\bcom\.geckolib\.animatable\.manager\.AnimatableManager\b', 'software.bernie.geckolib.animation.AnimatableManager'),
    (r'\bcom\.geckolib\.animation\.object\.PlayState\b', 'software.bernie.geckolib.animation.PlayState'),
    (r'\bcom\.geckolib\.animation\.state\.AnimationTest\b', 'software.bernie.geckolib.animation.AnimationState'),
    (r'\bAnimationTest<', 'AnimationState<'),
    (r'(\w+)\.setControllerSpeed\(', r'\1.getController().setAnimationSpeed('),
    (r'new AnimationController<(\w+)>\("', r'new AnimationController<\1>(this, "'),
    *GECKOLIB_RENDER_RULES,
    (r'\bcom\.geckolib\.', 'software.bernie.geckolib.'),
]

# ================================================================ world, blocks and saved data
# 26.1 shapes of block hooks, chunk positions, saved data and shapes that 1.21.1 names or shapes differently.

def _chunk_pos(text):
    """26.1's ChunkPos is a record (x(), z(), pack()); 1.21.1 has the fields x, z and toLong(). Rewrites calls on
    variables, fields and parameters declared as ChunkPos in the file."""
    if 'ChunkPos' not in text:
        return text
    for name in set(re.findall(r'\bChunkPos\s+(\w+)\s*(?=[=;,)])', text)):
        text = re.sub(r'(?<![\w.])' + name + r'\.(x|z)\(\)', name + r'.\1', text)
        text = re.sub(r'(?<![\w.])' + name + r'\.pack\(\)', name + '.toLong()', text)
    # a position made on the spot, and one handed straight to a chunk query (also from a `var` or a lambda parameter)
    text = re.sub(r'(\bnew (?:net\.minecraft\.world\.level\.)?ChunkPos\((?:[^()]|\((?:[^()]|\((?:[^()]|\([^()]*\))*\))*\))*\))\.pack\(\)', r'\1.toLong()', text)
    text = re.sub(r'\b(getChunk|getChunkNow|hasChunk)\((\w+)\.x\(\), \2\.z\(\)', r'\1(\2.x, \2.z', text)
    return re.sub(r'\.getChunk\(\)\.getPos\(\)\.pack\(\)', '.getChunk().getPos().toLong()', text)


def _registry_access(text):
    """26.1's RegistryAccess.lookup(key) gives the Registry; on 1.21.1 that is registry(key) (lookup gives a
    RegistryLookup). Rewrites registryAccess().lookup( and calls on variables declared as RegistryAccess."""
    text = re.sub(r'\.registryAccess\(\)\.lookup\(', '.registryAccess().registry(', text)
    if 'RegistryAccess' not in text:
        return text
    for name in set(re.findall(r'\bRegistryAccess\s+(\w+)\s*(?=[=;,)])', text)):
        text = re.sub(r'(?<![\w.])' + name + r'\.lookup\(', name + '.registry(', text)
    return text


HOLDER_SOUNDS = ['CAMEL_SADDLE', 'CHICKEN_STEP', 'GENERIC_DRINK', 'GENERIC_EAT', 'HONEY_DRINK', 'HORSE_ARMOR',
                 'HORSE_SADDLE', 'ITEM_BREAK', 'OMINOUS_BOTTLE_DISPOSE', 'PIG_SADDLE', 'PIG_STEP', 'SHIELD_BLOCK',
                 'SHIELD_BREAK', 'STRIDER_SADDLE', 'WOLF_ARMOR_BREAK', 'WOLF_STEP']

def _play_state_pause(text):
    """GeckoLib 4 has no PlayState.PAUSE: hold the pose with the controller's speed at 0 (the next state sets it back)."""
    out = []
    pos = 0
    for m in re.finditer(r'return (?:software\.bernie\.geckolib\.animation\.|com\.geckolib\.animation\.object\.)?PlayState\.PAUSE;', text):
        names = re.findall(r'\b(\w+)\s*->\s*\{', text[:m.start()])
        if not names:
            continue
        out.append(text[pos:m.start()])
        out.append('{ %s.getController().setAnimationSpeed(0); return PlayState.CONTINUE; }' % names[-1])
        pos = m.end()
    out.append(text[pos:])
    return ''.join(out)


BLOCK_FLAGS = {'UPDATE_NEIGHBORS': 1, 'UPDATE_CLIENTS': 2, 'UPDATE_ALL': 3, 'UPDATE_INVISIBLE': 4, 'UPDATE_IMMEDIATE': 8,
               'UPDATE_ALL_IMMEDIATE': 11, 'UPDATE_KNOWN_SHAPE': 16, 'UPDATE_SUPPRESS_DROPS': 32, 'UPDATE_MOVE_BY_PISTON': 64,
               'UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS': 256, 'UPDATE_SKIP_ON_PLACE': 512}
FLAG_TERM = r'(?:(?:[\w.]+\.)?UPDATE_\w+|\d+|(?i:\w*flags?\w*))'
FLAG_EXPR = re.compile(r'^' + FLAG_TERM + r'(?:\s*\|\s*' + FLAG_TERM + r')*$')
SET_BLOCK = re.compile(r'(?<![\w.])((?:\w+(?:\(\))?\.)*\w+(?:\(\))?)\.setBlock\(')


def _split_args(text, start):
    """The top level arguments of the call whose `(` ends just before `start`, and the index after its `)`; None if unbalanced."""
    depth, args, begin, i = 0, [], start, start
    while i < len(text):
        c = text[i]
        if c in '([{':
            depth += 1
        elif c in ')]}':
            if depth == 0:
                args.append(text[begin:i].strip())
                return args, i + 1
            depth -= 1
        elif c == ',' and depth == 0:
            args.append(text[begin:i].strip())
            begin = i + 1
        elif c == '"':
            i += 1
            while i < len(text) and text[i] != '"':
                i += 2 if text[i] == '\\' else 1
        i += 1
    return None


def _flags_value(expr):
    """The value of a flags expression of known constants and literals, or None."""
    value = 0
    for term in re.split(r'\s*\|\s*', expr):
        name = term.split('.')[-1]
        if not re.fullmatch(r'(?:[\w.]+\.)?UPDATE_\w+|\d+', term):  # an operator or a call: not a known value
            return None
        if term.isdigit():
            value |= int(term)
        elif name in BLOCK_FLAGS:
            value |= BLOCK_FLAGS[name]
        else:
            return None
    return value


FLAG_CONSTANT = re.compile(r'\bstatic final int (\w+)\s*=\s*([^;,]*UPDATE_[^;,]*);')


def _set_block_flags(text):
    """26.1's setBlock flags reach the removal hooks (preRemoveSideEffects needs no SKIP_BLOCK_ENTITY_SIDEEFFECTS flag,
    affectNeighborsAfterRemoval needs UPDATE_NEIGHBORS); 1.21.1's onRemove has none. A `level.setBlock(pos, state, flags)`
    whose flags are not plain UPDATE_ALL goes through zenocompat.BlockFlags.setBlock, which records them around the call."""
    if '.setBlock(' not in text:
        return text
    # flags kept in a constant of the file (`int OVERWRITE = Block.UPDATE_CLIENTS | ...`) count as what they say
    constants = dict(FLAG_CONSTANT.findall(text))
    out, last = [], 0
    for m in SET_BLOCK.finditer(text):
        if m.start() < last or m.group(1).endswith('BlockFlags'):
            continue
        parsed = _split_args(text, m.end())
        if parsed is None:
            continue
        args, end = parsed
        # an expression it cannot evaluate (`UPDATE_ALL & ~UPDATE_NEIGHBORS`, `UPDATE_CLIENTS + 16`) is still wrapped when it
        # names a flag, so the real value is recorded
        flags = constants.get(args[2].strip(), args[2]) if len(args) > 2 else ''
        if len(args) not in (3, 4) or not (FLAG_EXPR.match(flags) or 'UPDATE_' in flags):
            continue
        value = _flags_value(flags)
        if value is not None and value & 1 and not value & 256:
            continue
        out.append(text[last:m.start()])
        out.append('zenocompat.BlockFlags.setBlock(' + m.group(1) + ', ' + ', '.join(args) + ')')
        last = end
    out.append(text[last:])
    return ''.join(out)


WORLD_RULES = [
    _chunk_pos,
    _set_block_flags,
    (r'(?<![\w.])(?:net\.minecraft\.world\.level\.block\.)?Block\.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS\b', 'zenocompat.BlockFlags.SKIP_BLOCK_ENTITY_SIDEEFFECTS'),
    (r'\bnet\.minecraft\.world\.level\.ChunkPos\.containing\(', 'new net.minecraft.world.level.ChunkPos('),
    (r'\bnet\.minecraft\.world\.level\.ChunkPos\.pack\(', 'net.minecraft.world.level.ChunkPos.asLong('),
    (r'(?<![\w.])ChunkPos\.pack\(', 'ChunkPos.asLong('),
    _registry_access,
    # data attachments: 1.21.1 serializes with a Codec
    (r'\.serialize\(((?:[^()]|\((?:[^()]|\((?:[^()]|\([^()]*\))*\))*\))*?\.(?:fieldOf|optionalFieldOf)\((?:[^()]|\([^()]*\))*\))\)',
     r'.serialize(\1.codec())'),
    (r'(?<![\w.])ChunkPos\.containing\(', 'new ChunkPos('),

    # saved data: a type with an id and a codec (zenocompat.saveddata, the one saved data package)
    (r'\bnet\.minecraft\.world\.level\.saveddata\.SavedDataType\b', 'zenocompat.saveddata.SavedDataType'),
    _base('SavedData', 'zenocompat.saveddata.ZSavedData'),
    (RECV + r'\.getDataStorage\(\)\.(computeIfAbsent|get)\(', r'zenocompat.saveddata.SavedDataType.\2(\1.getDataStorage(), '),

    # block hooks: 1.21.1 updateShape takes (state, direction, neighbor state, level, pos, neighbor pos); the level
    # schedules ticks itself (26.1 ScheduledTickAccess) and gives the random source
    (r'(BlockState updateShape\()\s*BlockState (\w+),\s*LevelReader (\w+),\s*ScheduledTickAccess (\w+),\s*BlockPos (\w+),'
     r'\s*Direction (\w+),\s*BlockPos (\w+),\s*BlockState (\w+),\s*RandomSource (\w+)\s*\)(\s*\{)',
     r'\1BlockState \2, Direction \6, BlockState \8, net.minecraft.world.level.LevelAccessor \3, BlockPos \5, BlockPos \7)\10 '
     r'net.minecraft.world.level.LevelAccessor \4 = \3; RandomSource \9 = \3.getRandom();'),
    (r'\bsuper\.updateShape\(\s*(\w+),\s*(\w+),\s*\w+,\s*(\w+),\s*(\w+),\s*(\w+),\s*(\w+),\s*\w+\)', r'super.updateShape(\1, \4, \6, \2, \3, \5)'),
    (r'^import net\.minecraft\.world\.level\.ScheduledTickAccess;$', 'import net.minecraft.world.level.LevelAccessor;'),
    (r'\bScheduledTickAccess\b', 'LevelAccessor'),
    # comparators: 1.21.1 does not say from which side the comparator reads
    (r'(int getAnalogOutputSignal\(\s*BlockState \w+,\s*Level \w+,\s*BlockPos \w+),\s*Direction (\w+)\)(\s*\{)', r'\1)\3 Direction \2 = null;'),
    (r'(boolean propagatesSkylightDown\(\s*BlockState \w+)\)', r'\1, net.minecraft.world.level.BlockGetter skylightLevel, net.minecraft.core.BlockPos skylightPos)'),
    (r'\bsuper\.propagatesSkylightDown\((\w+)\)', r'super.propagatesSkylightDown(\1, skylightLevel, skylightPos)'),
    (r'\.noCollision\(\)', '.noCollission()'),
    # menus and crafting
    (r'\bnet\.minecraft\.world\.inventory\.ContainerInput\b', 'net.minecraft.world.inventory.ClickType'),
    (r'(?<![\w.])ContainerInput\b', 'ClickType'),
    (r'\bnet\.minecraft\.world\.entity\.player\.StackedItemContents\b', 'net.minecraft.world.entity.player.StackedContents'),
    (r'(?<![\w.])StackedItemContents\b', 'StackedContents'),
    (r'\.setRecipeUsed\((\w+),\s*', r'.setRecipeUsed(\1.level(), \1, '),
    # teleports: 26.1 Entity.teleport(TeleportTransition) is 1.21.1 changeDimension(DimensionTransition), same level too
    (r'\.teleport\(\s*new (?:net\.minecraft\.world\.level\.portal\.)?TeleportTransition\(', '.changeDimension(new net.minecraft.world.level.portal.DimensionTransition('),
    (r'\bnet\.minecraft\.world\.level\.portal\.TeleportTransition\b', 'net.minecraft.world.level.portal.DimensionTransition'),
    (r'(?<![\w.])TeleportTransition\b', 'DimensionTransition'),
    # entity types are built from a string id on 1.21.1
    (r'\.build\(ResourceKey\.create\(Registries\.ENTITY_TYPE,\s*(\w+)\)\)', r'.build(\1.toString())'),
    # permission levels: 1.21.1 checks a number
    (r'\.permissions\(\)\.hasPermission\((?:net\.minecraft\.server\.permissions\.)?Permissions\.COMMANDS_(MODERATOR|GAMEMASTER|ADMIN|OWNER)\)',
     lambda m: '.hasPermissions(' + {'MODERATOR': '1', 'GAMEMASTER': '2', 'ADMIN': '3', 'OWNER': '4'}[m.group(1)] + ')'),
    (r'\bDirection\.getApproximateNearest\(', 'Direction.getNearest('),
    # 26.1 moved the farm animals into packages of their own
    (r'\bnet\.minecraft\.world\.entity\.animal\.(?:pig|cow|sheep|chicken|rabbit|wolf|cat|parrot|squid|turtle)\.(\w+)\b', r'net.minecraft.world.entity.animal.\1'),
    # reload listeners: codec-based JSON listeners and the id/dependency event (zenocompat.resources, zenocompat.event)
    (r'\bnet\.neoforged\.neoforge\.event\.AddServerReloadListenersEvent\b', 'zenocompat.event.AddServerReloadListenersEvent'),
    (r'\bNeoForge\.EVENT_BUS\.addListener\(\(AddServerReloadListenersEvent ', 'AddServerReloadListenersEvent.listen((AddServerReloadListenersEvent '),
    (r'\bnet\.minecraft\.server\.packs\.resources\.SimpleJsonResourceReloadListener\b', 'zenocompat.resources.SimpleJsonResourceReloadListener'),
    # ingredients from holder sets (26.1) through zenocompat.Ingredients
    (r'(?<![\w.])Ingredient\.of\(', 'zenocompat.Ingredients.of('),
    (r'(?<![\w.])FluidIngredient\.of\(', 'zenocompat.Ingredients.fluidOf('),
    (r'\bExtraCodecs\.STRING_RGB_COLOR\b', 'zenocompat.ZCodecs.STRING_RGB_COLOR'),
    (r'(?<![\w.])Vec3\.STREAM_CODEC\b', 'zenocompat.ZCodecs.VEC3_STREAM'),
    (r'\.recipeAccess\(\)', '.getRecipeManager()'),
    # containers: removal updates comparators only (ContainerHelper's value IO forms: block entities with containers)
    (r'\bContainers\.updateNeighboursAfterDestroy\(\s*(\w+),\s*(\w+),\s*(\w+)\)', r'\2.updateNeighbourForOutputSignal(\3, \1.getBlock())'),
    (r'\.readIdentifier\(\)', '.readResourceLocation()'),
    (r'\.writeIdentifier\(', '.writeResourceLocation('),
    (r'\.setCustomParticle\(', '.setParticle('),  # area effect clouds
    (r'\.entityTags\(\)', '.getTags()'),
    # EntityType.create takes no spawn reason on 1.21.1
    (r'(\.create\(\s*[^,()]+),\s*MobSpawnType\.\w+\)', r'\1)'),
    # 26.1's BreakBlockEvent is 1.21.1's BlockEvent.BreakEvent (same constructor and player)
    (r'\bnet\.neoforged\.neoforge\.event\.level\.block\.BreakBlockEvent\b', 'net.neoforged.neoforge.event.level.BlockEvent.BreakEvent'),
    (r'(?<![\w.])BreakBlockEvent\b', 'BreakEvent'),
    (r'\bnet\.minecraft\.world\.level\.block\.entity\.BeaconBeamOwner\b', 'zenocompat.BeaconBeamOwner'),

    # shapes (zenocompat.ZShapes)
    (r'(?<![\w.])Block\.(column|boxes|cube)\(', r'zenocompat.ZShapes.\1('),
    (r'(?<![\w.])Shapes\.(rotateHorizontal|rotateAll|rotateAttachFace)\(', r'zenocompat.ZShapes.\1('),

    # players, containers, registries, sounds
    (r'\.getGameProfile\(\)\.name\(\)', '.getGameProfile().getName()'),
    (r'\.getGameProfile\(\)\.id\(\)', '.getGameProfile().getId()'),
    (r'\.getNonEquipmentItems\(\)', '.items'),
    (r'(\bfor\s*\(\s*(?:final\s+)?[\w.<>]+\s+\w+\s*:\s*)' + RECV + r'\.getInventory\(\)\s*\)', r'\1zenocompat.ZContainers.stacks(\2.getInventory()))'),
    (r'(?<![\w.])Unit\.STREAM_CODEC\b', 'net.minecraft.network.codec.StreamCodec.unit(Unit.INSTANCE)'),
    (r'\b(\w*(?:REGISTRY|[Rr]egistry))\.getValue\(', r'\1.get('),
    (r'\bSoundEvents\.(' + '|'.join(HOLDER_SOUNDS) + r')\.value\(\)', r'SoundEvents.\1'),
]
RULES += WORLD_RULES
# ================================================================ common code
# Entities (bases with 26.1's server hooks and value IO), saved data, item components and the 26.1 names of 1.21.1 types.
ENTITY_BASES = {'Entity': 'ZEntity', 'Mob': 'ZMob', 'PathfinderMob': 'ZPathfinderMob', 'Slime': 'ZSlime',
                'ThrowableProjectile': 'ZThrowableProjectile', 'ThrowableItemProjectile': 'ZThrowableItemProjectile',
                'AbstractHurtingProjectile': 'ZAbstractHurtingProjectile', 'AbstractArrow': 'ZAbstractArrow',
                'PartEntity': 'ZPartEntity'}
# 26.1 CompoundTag getters with defaults (ValueInput has the same names: zenocompat.Nbt overloads both).
TAG_GETTERS = r'getIntOr|getLongOr|getFloatOr|getDoubleOr|getBooleanOr|getStringOr|getCompoundOrEmpty|getListOrEmpty'

# x.getIntOr(..) -> zenocompat.Nbt.getIntOr(x, ..); mods add it to their rules.py until it joins COMMON_RULES.
TAG_RULE = (r'(?<![\w.])(?!zenocompat\.)' + RECV + r'\.(' + TAG_GETTERS + r')\(', r'zenocompat.Nbt.\2(\1, ')

def _entity_package(m):
    """26.1's subpackages of net.minecraft.world.entity (animal.cow, monster.zombie, ...) -> the 1.21.1 package."""
    new, old = ENTITY_MOVES.get(m.group(2), (None, None))
    if new is None or m.group(1) != new:
        return m.group(0)
    return 'net.minecraft.world.entity.' + old + '.' + m.group(2) if old else 'net.minecraft.world.entity.' + m.group(2)


COMMON_RULES = [
    (r'\bnet\.minecraft\.world\.entity\.((?:[a-z]+\.)*[a-z]+)\.([A-Z]\w*)\b', _entity_package),
    # ---- packages and names
    (r'\bnet\.minecraft\.advancements\.criterion\.', 'net.minecraft.advancements.critereon.'),
    (r'\bnet\.minecraft\.world\.entity\.projectile\.(?:throwableitemprojectile|hurtingprojectile|arrow)\.', 'net.minecraft.world.entity.projectile.'),
    (r'\bnet\.minecraft\.world\.entity\.vehicle\.boat\.AbstractBoat\b', 'net.minecraft.world.entity.vehicle.Boat'),
    (r'(?<![\w.])AbstractBoat\b', 'Boat'),
    (r'\bnet\.minecraft\.util\.Util\b', 'net.minecraft.Util'),
    (r'\b(Blocks|Items)\.IRON_CHAIN\b', r'\1.CHAIN'),

    # ---- entities
    *[_base(cls, 'zenocompat.entity.' + target) for cls, target in ENTITY_BASES.items()],
    (r'\bkill\(\s*(?:\w*[lL]evel\w*(?:\(\))?|\(ServerLevel\)\s*[\w.()]+)\s*\)', 'kill()'),
    (r'\bspawnAtLocation\(\s*\w*[lL]evel\w*\s*,\s*', 'spawnAtLocation('),
    # the kill credit lasts the given ticks (1.21.1's one-argument method keeps it for tickCount ticks)
    (r'(?<![\w.])((?:\w+(?:\(\))?\.)*\w+(?:\(\))?)\.setLastHurtByPlayer\(((?:[^(),]|\([^()]*\))+),\s*([\w.]+)\)',
     r'zenocompat.entity.KillCredit.remember(\1, \2, \3)'),
    (r'(?<![\w.])setLastHurtByPlayer\(((?:[^(),]|\([^()]*\))+),\s*([\w.]+)\)', r'zenocompat.entity.KillCredit.remember(this, \1, \2)'),
    # LivingDamageEvent.Post: 26.1's inflicted damage is before absorption, 1.21.1's new damage after
    (r'(?<![\w.])((?:\w+(?:\(\))?\.)*\w+(?:\(\))?)\.getInflictedDamage\(\)', r'zenocompat.event.DamageEvents.inflictedDamage(\1)'),
    (r'(?<![\w.])snapTo\(', 'moveTo('),
    (r'\bneedsSync\b', 'hurtMarked'),
    (r'\b((?:\w+(?:\(\))?\.)?getMoveControl\(\))\.setWait\(\)', r'zenocompat.entity.Moves.setWait(\1)'),
    (r'\.getSelectedSlot\(\)', '.selected'),
    (r'\bnew ((?:net\.minecraft\.server\.level\.)?ServerBossEvent)\((?:getUUID\(\)|(?:java\.util\.)?UUID\.randomUUID\(\)|\w*[uU][uU][iI][dD]\w*(?:\(\))?),\s*', r'new \1('),
    # 1.21.1's canBreatheUnderwater is final: answer NeoForge's drowning hook instead
    (r'(?:@Override\s+)?public boolean canBreatheUnderwater\(\)',
     'public boolean canDrownInFluidType(net.neoforged.neoforge.fluids.FluidType fluidType) { return fluidType == net.neoforged.neoforge.common.NeoForgeMod.WATER_TYPE.value() ? !breathesUnderwater() : super.canDrownInFluidType(fluidType); }\n\n    public boolean breathesUnderwater()'),
    # particles: 26.1 adds overrideLimiter and alwaysShow; 1.21.1 has the long-distance flag only when sent to one player
    (r'\.sendParticles\(([^,()]+),\s*([^,()]+(?:\([^()]*\))?),\s*(true|false),\s*(?:true|false),', r'.sendParticles(\1, \2, \3,'),
    (RECV + r'\.sendParticles\(([^,()]+(?:\([^()]*\))?),\s*true,\s*(?:true|false),', r'zenocompat.ZParticles.sendFar(\1, \2,'),
    (r'\.sendParticles\(([^,()]+(?:\([^()]*\))?),\s*(?:true|false),\s*(?:true|false),', r'.sendParticles(\1,'),
    (r'\b(SoundEvents\.\w+)\.value\(\)', r'zenocompat.ZSounds.value(\1)'),
    (r'\.isSolidRender\(\)', '.isSolidRender(zenocompat.Worlds.EMPTY, zenocompat.Worlds.ORIGIN)'),
    (r'\.isSolidRender\(net\.minecraft\.world\.level\.EmptyBlockGetter\.INSTANCE, net\.minecraft\.core\.BlockPos\.ZERO\)',
     '.isSolidRender(zenocompat.Worlds.EMPTY, zenocompat.Worlds.ORIGIN)'),
    (r'\.startRiding\(([^,()]+), (?:true|false), (?:true|false)\)', r'.startRiding(\1, true)'),
    (r'\.hurtOrSimulate\(', '.hurt('),
    (r'\bnet\.minecraft\.world\.item\.ItemInstance\b', 'net.minecraft.world.item.ItemStack'),
    (r'(?<![\w.])ItemInstance\b', 'ItemStack'),
    (r'(?<![\w.])(\w+)\.isLocked\(\)', r'zenocompat.storage.Locks.isLocked(\1)'),
    (r'(?<![\w.])oldPosition\(\)', 'zenocompat.Worlds.oldPosition(this)'),
    (r'(?<![\w.])((?:\w+\.)*\w+(?:\(\))?)\.oldPosition\(\)', r'zenocompat.Worlds.oldPosition(\1)'),
    # a fixed-time dimension's sky never darkens on 26.1 (the sky light level attribute defaults to 15); 1.21.1 derives
    # the darkening from the converted fixed time, so the one-argument brightness read goes through the helper
    (r'(?<![\w.])' + RECV + r'\.getMaxLocalRawBrightness\(((?:[^(),]|\((?:[^()]|\([^()]*\))*\))+)\)',
     r'zenocompat.Worlds.maxLocalRawBrightness(\1, \2)'),
    _play_state_pause,
    (r'\bBuiltInRegistries\.acquireBootstrapRegistrationLookup\((BuiltInRegistries\.\w+)\)', r'\1'),
    (r'\bnew ClickEvent\.(RunCommand|SuggestCommand|CopyToClipboard)\(((?:[^()]|\((?:[^()]|\([^()]*\))*\))*)\)',
     lambda m: 'new ClickEvent(ClickEvent.Action.%s, %s)' % ({'RunCommand': 'RUN_COMMAND', 'SuggestCommand': 'SUGGEST_COMMAND',
                                                              'CopyToClipboard': 'COPY_TO_CLIPBOARD'}[m.group(1)], m.group(2))),
    (r'\bnew ((?:net\.minecraft\.core\.particles\.)?ItemParticleOption)\(([\w.]+),\s*((?:net\.minecraft\.world\.item\.)?Items\.\w+)\)',
     r'new \1(\2, new ItemStack(\3))'),
    (r'(?<![\w.])isInGround\(\)', 'inGround'),
    (CHAIN + r'\.nextDamageWillBreak\(\)', r'zenocompat.item.Stacks.nextDamageWillBreak(\1)'),
    (r'(?!zenocompat\.item\.Stacks\b)' + CHAIN + r'\.hurtWithoutBreaking\(', lambda m: 'zenocompat.item.Stacks.hurtWithoutBreaking(' + m.group(1) + ', '),
    (r'\.create\(([\w.()]+),\s*(?:[a-z][\w.]*\.)?MobSpawnType\.\w+\)', r'.create(\1)'),  # EntityType.create takes no spawn reason on 1.21.1
    (r'\bboolean canBeCollidedWith\(\s*(?:@[\w.]+\s+)*Entity \w+\)', 'boolean canBeCollidedWith()'),
    (r'\bisInvulnerableToBase\(', 'isInvulnerableTo('),
    (r'\.teleport\((new DimensionTransition\b|' + RECV + r'\.findRespawnPositionAndUseSpawnBlock\()', r'.changeDimension(\1'),

    # ---- blocks
    # 26.1's supports_vegetation is the overworld substrate (1.21.1's dirt tag) and farmland
    (CHAIN + r'\.is\((?:net\.minecraft\.tags\.)?BlockTags\.SUPPORTS_VEGETATION\)',
     r'(\1.is(BlockTags.DIRT) || \1.getBlock() instanceof net.minecraft.world.level.block.FarmBlock)'),
    (r'\bBlockTags\.SUPPORTS_VEGETATION\b', 'BlockTags.DIRT'),
    (r'\bnet\.minecraft\.world\.level\.block\.VegetationBlock\b', 'net.minecraft.world.level.block.BushBlock'),
    (r'(?<![\w.])VegetationBlock\b', 'BushBlock'),
    (r'\.getOffset\((\w+)\)', r'.getOffset(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, \1)'),
    (r'\bvoid fallOn\(([^()]*), double (\w+)\)', r'void fallOn(\1, float \2)'),
    (r'\bItemStack pickupBlock\(((?:@[\w.]+\s+)*)LivingEntity\b', r'ItemStack pickupBlock(net.minecraft.world.entity.player.\1Player'),
    (r'\bnew BlockItem\(', 'new zenocompat.ZBlockItem('),
    (CHAIN + r'\.useItemDescriptionPrefix\(\)', r'zenocompat.item.ItemProps.withItemDescriptionPrefix(\1)'),

    # ---- positions, chunks, misc names
    (r'\bnet\.minecraft\.world\.level\.ChunkPos\.unpack\(', 'new net.minecraft.world.level.ChunkPos('),
    (r'(?<![\w.])ChunkPos\.unpack\(', 'new ChunkPos('),
    (r'\bSoundEvents\.SHEARS_SNIP\b', 'SoundEvents.SHEEP_SHEAR'),
    (r'\bCommands\.hasPermission\(', 'zenocompat.ZCommands.hasPermission('),
    (r'\bChunkStatus\.CODEC\b', 'net.minecraft.core.registries.BuiltInRegistries.CHUNK_STATUS.byNameCodec()'),
    (r'\bInteractionResult\.SUCCESS_SERVER\b', 'InteractionResult.CONSUME'),
    (r'\.hurtAndBreak\((\w+),\s*((?:\w+(?:\(\))?\.)*\w+(?:\(\))?),\s*((?:\w+(?:\(\))?\.)*getHand\(\)|hand)\)',
     r'.hurtAndBreak(\1, \2, net.minecraft.world.entity.LivingEntity.getSlotForHand(\3))'),

    # ---- block entities with containers
    _base('BaseContainerBlockEntity', 'zenocompat.ZBaseContainerBlockEntity'),
    _base('RandomizableContainerBlockEntity', 'zenocompat.ZRandomizableContainerBlockEntity'),
    (r'(?:(?<![\w.])|\bnet\.minecraft\.world\.)ContainerHelper\.(saveAllItems|loadAllItems)\(', r'zenocompat.storage.Containers.\1('),

    # ---- tags: TAG_RULE (below) is not in the list yet: ZenoFactory's 1.21.1 patches make the same edits by hand

    # ---- items: tool materials and consumables
    (r'\bnet\.minecraft\.world\.item\.ToolMaterial\b', 'zenocompat.item.ToolMaterial'),
    (r'\bItemTags\.(WOODEN|STONE|IRON|GOLD|DIAMOND|NETHERITE)_TOOL_MATERIALS\b', r'zenocompat.item.ToolMaterial.\1_TOOL_MATERIALS'),
    (r'\bnet\.minecraft\.world\.item\.component\.(Consumable|Consumables)\b', r'zenocompat.item.component.\1'),
    (r'\bnet\.minecraft\.world\.item\.consume_effects\.', 'zenocompat.item.consume_effects.'),
    (RECV + r'\.registerSimpleBlock\(', r'zenocompat.ZReg.simpleBlock(\1, '),
    (RECV + r'\.registerSimpleItem\(', r'zenocompat.ZReg.simpleItem(\1, '),
    (r'\bnew AmethystClusterBlock\(', 'zenocompat.ZBlocks.amethystCluster('),
]
RULES += COMMON_RULES

def _server_player_level(text):
    """26.1's ServerPlayer.level() is a ServerLevel; on 1.21.1 that is serverLevel(). Rewrites calls on names whose
    nearest preceding declaration in the file (variable, field, parameter, pattern) is a ServerPlayer. Any other
    `ServerLevel x = y.level();` (a receiver declared elsewhere, e.g. inherited) gets a cast: serverLevel() exists
    only on ServerPlayer on 1.21.1."""
    if 'ServerPlayer' not in text:
        return _cast_server_level(text)
    decls = [(m.start(), m.group(1), m.group(2)) for m in re.finditer(
        r'(?:\binstanceof\s+(?:final\s+)?|(?<![\w.]))((?:[\w.]+\.)?[A-Z]\w*(?:<[^<>]*>)?)\s+(\w+)\s*(?=[=;,):]|&&|\|\|)', text)]
    out, last = [], 0
    for m in re.finditer(r'(?<![\w.])(\w+)\.level\(\)', text):
        nearest = None
        for start, type_name, name in decls:
            if start >= m.start():
                break
            if name == m.group(1):
                nearest = type_name
        if nearest is not None and nearest.split('.')[-1] == 'ServerPlayer':
            out.append(text[last:m.start()])
            out.append(m.group(1) + '.serverLevel()')
            last = m.end()
    out.append(text[last:])
    return _cast_server_level(''.join(out))


def _cast_server_level(text):
    return re.sub(r'(?<![\w.])ServerLevel (\w+) = (\w+)\.level\(\);', r'ServerLevel \1 = (ServerLevel) \2.level();', text)


def _gui_layers(text):
    """RegisterGuiLayersEvent's register methods take 26.1's layers (drawing with a GuiGraphicsExtractor) from
    zenocompat.client.GuiLayers."""
    if 'RegisterGuiLayersEvent' not in text:
        return text
    return re.sub(r'(?<![\w.])((?!GuiLayers\b)\w+)\.(registerAbove|registerBelow|registerAboveAll|registerBelowAll)\(',
                  r'zenocompat.client.GuiLayers.\2(\1, ', text)


# an image expression: img, this.img, faces[i], entry.texture.getPixels()
IMG = r'((?:\w+(?:\[[^\]]*\])?(?:\(\))?\.)*\w+(?:\[[^\]]*\])?(?:\(\))?)'
GUARD = r'(?<![\w.])(?!zenocompat\.client\.NativeImages\.)'


def _native_image_pixels(text):
    """26.1's NativeImage pixels are ARGB (getPixel/setPixel); 1.21.1's are ABGR (getPixelRGBA/setPixelRGBA).
    Rewrites the two calls in files that use NativeImage or DynamicTexture."""
    if 'NativeImage' not in text and 'DynamicTexture' not in text:
        return text
    text = re.sub(GUARD + IMG + r'\.setPixel\(([^;]*?)\);', r'zenocompat.client.NativeImages.setPixel(\1, \2);', text)
    return re.sub(GUARD + IMG + r'\.getPixel\(', r'zenocompat.client.NativeImages.getPixel(\1, ', text)


# ================================================================ client rendering
# 26.1's render-state renderers, submit collector, camera state, render types, gizmos, key events and block tints, on
# the zenocompat.client types that implement them over 1.21.1.
CLIENT_RENDER_RULES = [
    _server_player_level,
    _gui_layers,
    _native_image_pixels,
    _base('Screen', 'zenocompat.client.ZScreen'),
    (r'\bnet\.minecraft\.client\.renderer\.blockentity\.BeaconRenderer\b', 'zenocompat.client.renderer.blockentity.BeaconRenderer'),
    (r'\bnet\.minecraft\.client\.color\.item\.ItemTintSource\b', 'zenocompat.client.color.ItemTintSource'),
    (r'\bRegisterColorHandlersEvent\.ItemTintSources\b', 'zenocompat.client.color.ItemTintSourcesEvent'),
    # the hotbar slot is a field on 1.21.1; the window state keys are Screen's statics
    (RECV + r'\.setSelectedSlot\(([^;]*)\);', r'\1.selected = \2;'),
    (RECV + r'\.getSelectedSlot\(\)', r'\1.selected'),
    (r'\b(?:net\.minecraft\.client\.)?Minecraft\.getInstance\(\)\.(hasShiftDown|hasControlDown|hasAltDown)\(\)', r'net.minecraft.client.gui.screens.Screen.\1()'),
    (r'\.resizeGui\(\)', '.resizeDisplay()'),
    (r'\.getToastManager\(\)', '.getToasts()'),
    (r'\bClientboundSetHeldSlotPacket\b', 'ClientboundSetCarriedItemPacket'),
    # a button is pressed without an input event; Screenshot.grab has no downscale factor
    (r'(\w+)\.onPress\(\s*new [\w.]*KeyEvent\([^()]*\)\s*\)', r'\1.onPress()'),
    (r'\bScreenshot\.grab\(((?:[^,()]|\([^()]*\))+),\s*((?:[^,()]|\([^()]*\))+),\s*((?:[^,()]|\([^()]*\))+),\s*\d+,', r'Screenshot.grab(\1, \2, \3,'),
    (r'\bnew DynamicTexture\(\(\)\s*->\s*(?:[^,()]|\((?:[^()]|\([^()]*\))*\))*,\s*', 'new DynamicTexture('),
    (r'\bnet\.minecraft\.client\.renderer\.(SubmitNodeCollector|OrderedSubmitNodeCollector)\b', r'zenocompat.client.renderer.\1'),
    (r'\bnet\.minecraft\.client\.renderer\.blockentity\.BlockEntityRenderer\b', 'zenocompat.client.renderer.blockentity.BlockEntityRenderer'),
    (r'\bnet\.minecraft\.client\.renderer\.blockentity\.state\.BlockEntityRenderState\b',
     'zenocompat.client.renderer.blockentity.state.BlockEntityRenderState'),
    (r'\bnet\.minecraft\.client\.renderer\.feature\.ModelFeatureRenderer\b', 'zenocompat.client.renderer.feature.ModelFeatureRenderer'),
    (r'\bnet\.minecraft\.client\.renderer\.state\.level\.CameraRenderState\b', 'zenocompat.client.renderer.state.level.CameraRenderState'),
    (r'\bnet\.minecraft\.client\.renderer\.entity\.EntityRenderer\b', 'zenocompat.client.renderer.entity.EntityRenderer'),
    (r'\bnet\.minecraft\.client\.renderer\.entity\.state\.(EntityRenderState|ThrownItemRenderState)\b',
     r'zenocompat.client.renderer.entity.state.\1'),
    (r'\bnet\.minecraft\.client\.renderer\.item\.(ItemStackRenderState|ItemModelResolver)\b', r'zenocompat.client.renderer.item.\1'),
    (RECV + r'\.getItemModelResolver\(\)', r'zenocompat.client.renderer.item.ItemModelResolver.of(\1)'),
    (r'\b(context|ctx)\.font\(\)', r'\1.getFont()'),  # 26.1's BlockEntityRendererProvider.Context is a record
    (r'\bnet\.minecraft\.client\.renderer\.rendertype\.RenderTypes\b', 'zenocompat.client.renderer.rendertype.RenderTypes'),
    (r'\bnet\.minecraft\.client\.renderer\.rendertype\.RenderType\b', 'net.minecraft.client.renderer.RenderType'),
    (r'\bnet\.minecraft\.gizmos\.', 'zenocompat.client.gizmos.'),
    (r'\bnet\.minecraft\.client\.input\.(KeyEvent|InputWithModifiers)\b', r'zenocompat.client.\1'),
    # A widget's keyPressed(KeyEvent) (EditBox and the like) takes the three numbers on 1.21.1; screens built on
    # ZContainerScreen keep the 26.1 hook, so super calls are left alone.
    (r'(?<!super)\.keyPressed\((\w+)\)', r'.keyPressed(\1.key(), \1.scancode(), \1.modifiers())'),
    (r'\bnet\.neoforged\.neoforge\.client\.network\.ClientPacketDistributor\b', 'zenocompat.client.network.ClientPacketDistributor'),
    (r'\bnet\.minecraft\.client\.color\.block\.(BlockTintSources?)\b', r'zenocompat.client.color.\1'),
    (r'\bRegisterColorHandlersEvent\.BlockTintSources\b', 'zenocompat.client.color.BlockTintSourcesEvent'),
    (r'\bnet\.minecraft\.client\.renderer\.block\.BlockAndTintGetter\b', 'net.minecraft.world.level.BlockAndTintGetter'),
    (r'\bnet\.minecraft\.client\.renderer\.block\.FluidModel\b', 'zenocompat.client.renderer.block.FluidModel'),
    (r'\bnet\.minecraft\.client\.resources\.model\.sprite\.Material\b', 'zenocompat.client.resources.model.sprite.Material'),
    (r'\bnet\.neoforged\.neoforge\.client\.fluid\.FluidTintSource\b', 'zenocompat.client.fluid.FluidTintSource'),
    (r'\bnet\.neoforged\.neoforge\.client\.event\.RegisterFluidModelsEvent\b', 'zenocompat.client.event.RegisterFluidModelsEvent'),
    # ---- game tests and calls that read the 26.1 shapes
    # GameTestHelper.fail takes a Component on 26.1, a String on 1.21.1.
    (r'\.fail\((?:net\.minecraft\.network\.chat\.)?Component\.literal\((.*)\)\);', r'.fail(\1);'),
    # A recipe is looked up by id on 1.21.1 (26.1: by registry key).
    (r'(?:net\.minecraft\.resources\.)?ResourceKey\.create\((?:net\.minecraft\.core\.registries\.)?Registries\.RECIPE,\s*((?:[^()]|\((?:[^()]|\([^()]*\))*\))*)\)', r'\1'),
    (r'\b(?:net\.minecraft\.resources\.)?ResourceKey<(?:net\.minecraft\.world\.item\.crafting\.)?Recipe<\?>>', 'net.minecraft.resources.ResourceLocation'),
    # 26.1 Ingredient.items() / FluidIngredient.fluids(): holders of the matching content (zenocompat.Ingredients)
    (r'((?<![\w.])\w+(?:\.\w+\((?:[^()]|\([^()]*\))*\))*)\.ingredient\(\)\.items\(\)', r'zenocompat.Ingredients.items(\1.ingredient())'),
    (r'((?<![\w.])\w+(?:\.\w+\((?:[^()]|\([^()]*\))*\))*)\.ingredient\(\)\.fluids\(\)', r'zenocompat.Ingredients.fluids(\1.ingredient())'),
    # 26.1 Direction.getNearest with a fallback for ties
    (r'\bDirection\.getNearest\(((?:[^(),]|\([^()]*\))+),\s*((?:[^(),]|\([^()]*\))+),\s*((?:[^(),]|\([^()]*\))+),\s*((?:[^(),]|\([^()]*\))+)\)',
     r'zenocompat.Directions.getNearest(\1, \2, \3, \4)'),
    # 26.1 recipes list optional ingredients and a placement info; 1.21.1 has a plain ingredient list.
    (r'\.getIngredients\(\)\.stream\(\)\.flatMap\((?:java\.util\.)?Optional::stream\)', '.getIngredients().stream()'),
    (r'\.placementInfo\(\)\.ingredients\(\)', '.getIngredients()'),
    # A comparator's reading is asked without a side on 1.21.1.
    (r'\.getAnalogOutputSignal\(((?:[^(),]|\([^()]*\))+), ((?:[^(),]|\([^()]*\))+), (?:Direction\.\w+|\w+)\)', r'.getAnalogOutputSignal(\1, \2)'),
    # Loading a block entity from a value input: 1.21.1 takes the tag and the registries.
    (r'\.(loadWithComponents|loadCustomOnly)\((?:zenocompat\.storage\.)?TagValueInput\.create\((?:zenocompat\.storage\.)?ProblemReporter\.DISCARDING, '
     r'((?:[^(),]|\([^()]*\))+), ((?:[^(),]|\([^()]*\))+)\)\)', r'.\1(\3, \2)'),
]
RULES += CLIENT_RENDER_RULES

# ---- more client calls (1.21.1 names and shapes of calls the 26.1 client code makes)
CLIENT_CALL_RULES = [
    (r'\bnet\.minecraft\.client\.renderer\.RenderPipelines\b', 'zenocompat.client.renderer.RenderPipelines'),
    (r'\bnet\.minecraft\.client\.renderer\.fog\.FogData\b', 'zenocompat.client.FogData'),
    # 26.1's fog data of a RenderFog event
    (r'\b(\w+)\.getFogData\(\)', r'zenocompat.client.FogData.of(\1)'),
    # 26.1's per-source gain: 1.21.1's updateSourceVolume only recomputes a non-master source from the options
    (r'(?<![\w.])([A-Za-z_]\w*(?:\([^()]*\))?(?:\.\w+(?:\([^()]*\))?)*)\.updateCategoryVolume\(',
     r'zenocompat.client.SoundGains.update(\1, '),
    (r'(?<![\w.])((?:mc|minecraft)|Minecraft\.getInstance\(\))\.getMusicVolume\(\)', '1.0F'),
    (r'(?<![\w.])(sound(?:Instance)?)\.getIdentifier\(\)', r'\1.getLocation()'),
    # a living entity's use time with the partial tick
    (r'(?<![\w.])(\w+(?:\.\w+)*)\.getTicksUsingItem\((\w+)\)', r'(\1.isUsingItem() ? \1.getTicksUsingItem() + \2 : 0.0F)'),
    # the book screens' Done button row: 1.21.1 puts it at y 196
    (r'\.getNearPlane\((\w+)\)', '.getNearPlane()'),
    (r'(?<![\w.])menuControlsTop\(\)', '196'),
    # a registry looked up by key, then a value by id
    (r'\.registryAccess\(\)\.lookupOrThrow\(((?:[^()]|\([^()]*\))*)\)\.getValue\(', r'.registryAccess().registryOrThrow(\1).get('),
    # key tests take the event's numbers
    (r'\.matches\((event|keyEvent)\)', r'.matches(\1.key(), \1.scancode())'),
    (r'\.matchesMouse\((event|mouseEvent)\)', r'.matchesMouse(\1.button())'),
    # InputConstants.isKeyDown takes the window handle
    (r'(\bInputConstants\.isKeyDown\(\s*[\w.]*?(?<!getWindow\(\)\.)getWindow\(\))(?=,)', r'\1.getWindow()'),
    (r'\bFastColor\.ARGB32\.(red|green|blue|alpha)Float\(', r'zenocompat.ZColors.\1Float('),
    (r'\bFastColor\.ARGB32\.colorFromFloat\(', 'zenocompat.ZColors.colorFromFloat('),
    # SoundManager.play gives a play result on 26.1
    (r'\b((?:\w+(?:\(\))?\.)*)getSoundManager\(\)\.play\(', r'zenocompat.client.SoundPlayer.play(\1getSoundManager(), '),
    (r'\bSoundEngine\.PlayResult\b', 'zenocompat.client.SoundPlayer.PlayResult'),
    # GameRenderer.projectPointToScreen
    (r'\b((?:\w+(?:\(\))?\.)*[gG]ameRenderer(?:\(\))?)\.projectPointToScreen\(', r'zenocompat.client.GameRenderers.projectPointToScreen(\1, '),
]
RULES += CLIENT_CALL_RULES

def _registry_variables(text):
    """26.1's RegistryAccess.lookupOrThrow gives a Registry: getValue(id), get(id) giving an Optional holder and get(tag)
    giving an Optional set. A variable that takes one and uses those calls becomes a 1.21.1 Registry (registryOrThrow:
    get(id), getHolder(id), getTag(tag)); one that is only passed on or asked for getOrThrow stays a lookup."""
    if '.lookupOrThrow(' not in text:
        return text
    for m in list(re.finditer(r'\b(?:var|Registry<[\w.<>?]+>)\s+(\w+)\s*=\s*([\w.()]*?\.registryAccess\(\))\.lookupOrThrow\(', text)):
        name = m.group(1)
        if not re.search(r'(?<![\w.])' + name + r'\.(?:getValue|get)\(', text):
            continue
        text = text.replace(m.group(0), m.group(0).replace('.lookupOrThrow(', '.registryOrThrow('))
        text = re.sub(r'(?<![\w.])' + name + r'\.get\(((?:[^()]|\([^()]*\))*[Tt]ag(?:[^()]|\([^()]*\))*)\)', name + r'.getTag(\1)', text)
        text = re.sub(r'(?<![\w.])' + name + r'\.getOrThrow\(', name + '.getHolderOrThrow(', text)
        text = re.sub(r'(?<![\w.])' + name + r'\.getValue\(', name + '.get(', text)
        text = re.sub(r'(?<![\w.])' + name + r'\.get\(((?:[^()]|\([^()]*\))*)\)\.(?=orElse|isPresent|get\(|map|ifPresent|orElseThrow)',
                      lambda mm: name + ('.getTag(' if re.search(r'[Tt]ag', mm.group(1)) else '.getHolder(') + mm.group(1) + ').', text)
    return text


# ---- calls that game tests and other server code make on APIs 26.1 reshaped
# Each rule applies to a spelling that only the 26.1 API has, so it changes nothing else.
API_CALL_RULES = [
    # 26.1 sorts mobs into packages by family; 1.21.1 keeps them in `monster` and `animal`
    (r'\bnet\.minecraft\.world\.entity\.monster\.(?:zombie|skeleton|spider|illager)\.(\w+)\b', r'net.minecraft.world.entity.monster.\1'),
    (r'\bnet\.minecraft\.world\.entity\.animal\.(?:pig|sheep|cow|chicken|rabbit|fox|panda|parrot|polarbear|turtle|squid|bee|wolf|feline|dolphin)\.(\w+)\b',
     r'net.minecraft.world.entity.animal.\1'),
    # GameTestHelper.getBlockEntity(pos, Type.class) checks and casts; 1.21.1's has no class argument
    (r'(\b\w+)\.getBlockEntity\(((?:[^(),]|\((?:[^()]|\([^()]*\))*\))+),\s*([\w.]+)\.class\)', r'((\3) \1.getBlockEntity(\2))'),
    _registry_variables,
    # RegistryAccess.lookupOrThrow gives a Registry on 26.1; where one is declared, 1.21.1 says registryOrThrow
    (r'(\bRegistry<[\w.<>?]+>\s+\w+\s*=\s*[^;=]*?\.registryAccess\(\))\.lookupOrThrow\(', r'\1.registryOrThrow('),
    # Entity.kill takes the level on 26.1
    (r'\.kill\(((?:\w+\.)*\w*[Ll]evel\w*(?:\(\))?)\)', '.kill()'),
    # a mob's loot table is optional on 26.1
    (r'\.getLootTable\(\)\.orElseThrow\(\)', '.getLootTable()'),
    # the spawner entries of a biome: weighted list of Weighted<SpawnerData> (26.1) or SpawnerData (1.21.1)
    (r'(\.getMobs\([^;]*?\.anyMatch\((\w+) -> [^;]*?)\b\2\.value\(\)\.type\(\)', r'\1\2.type'),
    # recipes by type; a use result that says whether it consumed the action
    (r'\.getRecipeManager\(\)\.recipeMap\(\)\.byType\(', '.getRecipeManager().getAllRecipesFor('),
    (r'\.use\(((?:[^()]|\([^()]*\))*)\)\.consumesAction\(\)', r'.useItem(\1).consumesAction()'),
    # item predicates take items, not a registry and items
    (r'(\bItemPredicate\.Builder\.item\(\)\s*\.of\()BuiltInRegistries\.ITEM,\s*', r'\1'),
]
RULES += API_CALL_RULES


def _entity_type_tags(text):
    """26.1's Entity.is(TagKey<EntityType<?>>): 1.21.1 asks the entity's type. Covers NeoForge's entity type tags and the
    tags the file declares."""
    names = [r'(?:net\.neoforged\.neoforge\.common\.)?Tags\.EntityTypes\.\w+']
    names += sorted(set(re.findall(r'\bTagKey<EntityType<\?>>\s+([A-Z_0-9]+)\b', text)))
    def entity_only(m):
        # a holder of a type already answers is(tag)
        if re.search(r'(?:wrapAsHolder\([^()]*(?:\([^()]*\))?\)|builtInRegistryHolder\(\)|\b\w*[hH]older(?:\(\))?)$', m.string[:m.start()]):
            return m.group(0)
        return '.getType().is(' + m.group(1) + ')'
    return re.sub(r'(?<!getType\(\))(?<![Tt]ype)\.is\((' + '|'.join(names) + r')\)', entity_only, text)


def _value_output_entities(text):
    """Entity.saveWithoutId takes the tag on 1.21.1: a TagValueOutput gives the one it writes into."""
    for name in set(re.findall(r'\b(?:TagValueOutput|var)\s+(\w+)\s*=\s*(?:zenocompat\.storage\.)?TagValueOutput\.', text)):
        text = re.sub(r'\.saveWithoutId\(' + name + r'\)', '.saveWithoutId(' + name + '.buildResult())', text)
    return text


# ---- more calls 26.1 reshaped (each spelling exists only there)
MORE_CALL_RULES = [
    (r'\bnet\.minecraft\.world\.level\.ServerExplosion\b', 'net.minecraft.world.level.Explosion'),
    (r'(?<![\w.])ServerExplosion\.getSeenPercent\(', 'Explosion.getSeenPercent('),
    (r'\bnet\.minecraft\.world\.entity\.projectile\.AbstractThrownPotion\b', 'net.minecraft.world.entity.projectile.ThrownPotion'),
    (r'(?<![\w.])AbstractThrownPotion\b', 'ThrownPotion'),
    (r'(?<![\w.])((?:mc|minecraft)|Minecraft\.getInstance\(\))\.getDeltaTracker\(\)', r'\1.getTimer()'),
    (r'\.isWithinBlockInteractionRange\(', '.canInteractWithBlock('),
    # Player.getDestroySpeed(state, pos) is NeoForge's getDigSpeed (an item stack's takes the state alone)
    (r'\b([pP]layer)\.getDestroySpeed\((\w+), (\w+)\)', r'\1.getDigSpeed(\2, \3)'),
    # a shape moved by a block's offset (1.21.1's move takes three numbers)
    (r'(?<![\w.])([A-Z_0-9]+|\w*[sS]hape)\.move\((\w+\.getOffset\((?:[^()]|\([^()]*\))*\))\)', r'zenocompat.ZShapes.move(\1, \2)'),
    (r'\.interact\((\w+), ((?:net\.minecraft\.world\.)?InteractionHand\.\w+), (?:net\.minecraft\.world\.phys\.)?Vec3\.ZERO\)', r'.interact(\1, \2)'),
    # a position made on the spot, packed (ChunkPos.containing is a constructor only after the earlier rules)
    (r'(\bnew (?:net\.minecraft\.world\.level\.)?ChunkPos\((?:[^()]|\((?:[^()]|\([^()]*\))*\))*\))\.pack\(\)', r'\1.toLong()'),
    # a cooldown group is the item itself
    (r'\.getCooldowns\(\)\.removeCooldown\((\w+)\.getCooldowns\(\)\.getCooldownGroup\((\w+)\)\)', r'.getCooldowns().removeCooldown(\2.getItem())'),
    # a stack asks its item whether something repairs it
    (r'(?<![\w.])(\w+)\.isValidRepairItem\((?=new )', r'\1.getItem().isValidRepairItem(\1, '),
    # a recipe holder's id is the id itself
    (r'(?<![\w.])(holder|h|recipe)\.id\(\)\.location\(\)', r'\1.id()'),
    _value_output_entities,
    (r'\.load\((?:zenocompat\.storage\.)?TagValueInput\.create\((?:zenocompat\.storage\.)?ProblemReporter\.DISCARDING, '
     r'(?:[^(),]|\([^()]*\))+, ((?:[^(),]|\([^()]*\))+)\)\)', r'.load(\1)'),
    (r'(?<![\w.])(server|level\.getServer\(\))\.setWeatherParameters\(', r'\1.overworld().setWeatherParameters('),
    (r'\.getForceLoadedChunks\(\)', '.getForcedChunks()'),
    (r'\bSoundEvents\.LEAD_TIED\b', 'SoundEvents.LEASH_KNOT_PLACE'),
    (r'\bSoundEvents\.LEAD_BREAK\b', 'SoundEvents.LEASH_KNOT_BREAK'),
    _entity_type_tags,
]
RULES += MORE_CALL_RULES
