package at.petrak.hexcasting.datagen.tag;

import at.petrak.hexcasting.api.casting.ActionRegistryEntry;
import at.petrak.hexcasting.api.mod.HexTags;
import at.petrak.hexcasting.xplat.IXplatAbstractions;
import at.petrak.hexcasting.xplat.Platform;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.KeyTagProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;

import java.util.concurrent.CompletableFuture;

import static at.petrak.hexcasting.api.HexAPI.modLoc;

public class HexActionTagProvider extends KeyTagProvider<ActionRegistryEntry> {
    public HexActionTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> provider) {
        super(output, IXplatAbstractions.INSTANCE.getActionRegistry().key(), provider);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // In-game almost all great spells are always per-world
        for (var normalGreat : new String[]{
            "lightning", "flight", "create_lava", "teleport/great", "sentinel/create/great",
            "dispel_rain", "summon_rain", "brainsweep", "craft/battery", "three_suns_adrift",
            "infinite_void",
            "potion/regeneration", "potion/night_vision", "potion/absorption", "potion/haste", "potion/strength"
        }) {
            var loc = modLoc(normalGreat);
            var key = ResourceKey.create(IXplatAbstractions.INSTANCE.getActionRegistry().key(), loc);
            tag(ersatzActionTag(HexTags.Actions.REQUIRES_ENLIGHTENMENT)).add(key);
            tag(ersatzActionTag(HexTags.Actions.CAN_START_ENLIGHTEN)).add(key);
            tag(ersatzActionTag(HexTags.Actions.PER_WORLD_PATTERN)).add(key);
        }
        // deciding that akashic write can be just a normal spell (as a treat)

        // 无为转变改为卓越法术：需要启蒙才能施放，也可作为启蒙起点。
        // 但它保留固定图案（不加入 per_world_pattern），因此不放进上面的循环。
        var idleTransfiguration = ResourceKey.create(IXplatAbstractions.INSTANCE.getActionRegistry().key(),
            modLoc("life/idle_transfiguration"));
        tag(ersatzActionTag(HexTags.Actions.REQUIRES_ENLIGHTENMENT)).add(idleTransfiguration);
        tag(ersatzActionTag(HexTags.Actions.CAN_START_ENLIGHTEN)).add(idleTransfiguration);
    }

    private static TagKey<ActionRegistryEntry> ersatzActionTag(TagKey<ActionRegistryEntry> real) {
        if (IXplatAbstractions.INSTANCE.platform() == Platform.FABRIC) {
            // Vanilla (and Fabric) has a bug here where it *writes* hexcasting action tags to `.../tags/action`
            // instead of `.../tags/hexcasting/action`.
            // So we pull this bullshit
            var fakeKey = ResourceKey.<ActionRegistryEntry>createRegistryKey(
                Identifier.fromNamespaceAndPath("foobar", "hexcasting/tags/action"));
            return TagKey.create(fakeKey, real.location());
        } else {
            return real;
        }
    }
}
