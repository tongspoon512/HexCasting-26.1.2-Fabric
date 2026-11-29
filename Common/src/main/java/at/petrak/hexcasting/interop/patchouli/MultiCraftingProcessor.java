/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package at.petrak.hexcasting.interop.patchouli;

import at.petrak.hexcasting.api.HexAPI;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import vazkii.patchouli.api.IComponentProcessor;
import vazkii.patchouli.api.IVariable;
import vazkii.patchouli.api.IVariableProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class MultiCraftingProcessor implements IComponentProcessor {
    private List<CraftingRecipe> recipes;
    private boolean shapeless = true;
    private int longestIngredientSize = 0;
    private boolean hasCustomHeading;

    @Override
    public void setup(Level level, IVariableProvider vars) {
        HolderLookup.Provider registries = level.registryAccess();
        List<String> names = vars.get("recipes", registries).asStream(registries)
            .map(IVariable::asString).collect(Collectors.toList());
        this.recipes = new ArrayList<>();
        for (String name : names) {
            // 与 BrainsweepProcessor 同理：条目里可能已经带命名空间
            Identifier id = Identifier.tryParse(name);
            CraftingRecipe recipe = id == null ? null : PatchouliUtils.getRecipe(RecipeType.CRAFTING, id);
            if (recipe != null) {
                recipes.add(recipe);
                if (shapeless) {
                    shapeless = !(recipe instanceof ShapedRecipe);
                }
                for (Ingredient ingredient : recipe.placementInfo().ingredients()) {
                    int size = (int) ingredient.items().count();
                    if (longestIngredientSize < size) {
                        longestIngredientSize = size;
                    }
                }
            } else {
                HexAPI.LOGGER.warn("Missing crafting recipe " + name);
            }
        }
        this.hasCustomHeading = vars.has("heading");
    }

    @Override
    public IVariable process(Level level, String key) {
        if (recipes.isEmpty()) {
            return null;
        }
        if (key.equals("heading")) {
            if (!hasCustomHeading) {
                return IVariable.from(PatchouliUtils.getResultItem(recipes.get(0), level).getHoverName(),
                    level.registryAccess());
            }
            return null;
        }
        if (key.startsWith("input")) {
            int index = Integer.parseInt(key.substring(5)) - 1;
            int shapedX = index % 3;
            int shapedY = index / 3;
            List<Ingredient> ingredients = new ArrayList<>();
            for (CraftingRecipe recipe : recipes) {
                if (recipe instanceof ShapedRecipe shaped) {
                    if (shaped.getWidth() < shapedX + 1) {
                        ingredients.add(null);
                    } else {
                        int realIndex = index - (shapedY * (3 - shaped.getWidth()));
                        var list = shaped.getIngredients();
                        ingredients.add(list.size() > realIndex
                            ? list.get(realIndex).orElse(null)
                            : null);
                    }

                } else {
                    var list = recipe.placementInfo().ingredients();
                    ingredients.add(list.size() > index ? list.get(index) : null);
                }
            }
            return PatchouliUtils.interweaveIngredients(ingredients, longestIngredientSize, level.registryAccess());
        }
        if (key.equals("output")) {
            var registries = level.registryAccess();
            return IVariable.wrapList(
                recipes.stream().map(recipe -> PatchouliUtils.getResultItem(recipe, level))
                    .map(stack -> IVariable.from(stack, registries)).collect(Collectors.toList()),
                registries);
        }
        if (key.equals("shapeless")) {
            return IVariable.wrap(shapeless);
        }
        return null;
    }
}
