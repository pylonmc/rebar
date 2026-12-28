package io.github.pylonmc.rebar.test.recipe;

import io.github.pylonmc.rebar.recipe.RecipeType;
import io.github.pylonmc.rebar.recipe.ingredient.FluidOrItem;
import io.github.pylonmc.rebar.recipe.vanilla.CraftingRecipeShape;
import io.github.pylonmc.rebar.recipe.vanilla.ShapedRebarRecipe;
import io.github.pylonmc.rebar.test.RebarTest;
import io.github.pylonmc.rebar.test.item.TestItems;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.recipe.CraftingBookCategory;

public class TestRecipes {

    private TestRecipes() {}

    public static final ShapedRebarRecipe STICKY_STICK_RECIPE = new ShapedRebarRecipe(
            CraftingRecipeShape.builder()
                    .pattern(
                            " s ",
                            "sSs",
                            " s "
                    )
                    .fuzzyIngredient('s', Material.STICK)
                    .fuzzyIngredient('S', TestItems.STICKY_STICK_STACK)
                    .build(),
            FluidOrItem.of(ItemStack.of(Material.DIAMOND)),
            CraftingBookCategory.MISC,
            "",
            RebarTest.key("sticky_stick_shaped")
    );

    public static void register() {
        RecipeType.VANILLA_SHAPED.addRecipe(STICKY_STICK_RECIPE);
        RecipeType.processRecipeQueue();
    }
}
