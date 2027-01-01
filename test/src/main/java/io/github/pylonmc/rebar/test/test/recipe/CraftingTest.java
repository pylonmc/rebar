package io.github.pylonmc.rebar.test.test.recipe;

import io.github.pylonmc.rebar.recipe.RecipeType;
import io.github.pylonmc.rebar.recipe.ingredient.FluidOrItem;
import io.github.pylonmc.rebar.recipe.ingredient.ItemChoice;
import io.github.pylonmc.rebar.recipe.vanilla.CraftingRecipeShape;
import io.github.pylonmc.rebar.recipe.vanilla.ShapedRebarRecipe;
import io.github.pylonmc.rebar.recipe.vanilla.ShapelessRebarRecipe;
import io.github.pylonmc.rebar.test.RebarTest;
import io.github.pylonmc.rebar.test.base.SyncTest;
import io.github.pylonmc.rebar.test.item.TestItems;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.recipe.CraftingBookCategory;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class CraftingTest extends SyncTest {

    @Override
    protected void test() {
        ItemStack stickyStick = TestItems.STICKY_STICK_STACK;
        ItemStack diamond = ItemStack.of(Material.DIAMOND);
        ItemStack nothing = ItemStack.of(Material.AIR);
        ItemStack normalStick = ItemStack.of(Material.STICK);

        // Shaped
        {
            RecipeType.VANILLA_SHAPED.addRecipe(new ShapedRebarRecipe(
                    CraftingRecipeShape.builder()
                            .pattern(
                                    " s ",
                                    "sSs",
                                    " s "
                            )
                            .fuzzyIngredient('s', Material.STICK)
                            .fuzzyIngredient('S', stickyStick)
                            .build(),
                    FluidOrItem.of(diamond),
                    CraftingBookCategory.MISC,
                    "",
                    RebarTest.key("sticky_stick_shaped"))
            );
            ItemStack[] crafting = {
                    nothing, normalStick, nothing,
                    normalStick, stickyStick, normalStick,
                    nothing, normalStick, nothing
            };
            RecipeType.processRecipeQueue();
            assertThat(Bukkit.craftItem(crafting, RebarTest.testWorld))
                    .isEqualTo(diamond);
        }

        // Shapeless
        {
            RecipeType.VANILLA_SHAPELESS.addRecipe(new ShapelessRebarRecipe(
                    List.of(ItemChoice.fuzzy(diamond), ItemChoice.fuzzy(stickyStick)),
                    FluidOrItem.of(normalStick),
                    CraftingBookCategory.MISC,
                    "",
                    RebarTest.key("sticky_stick_shapeless")
            ));
            ItemStack[] crafting = new ItemStack[9];
            Arrays.fill(crafting, nothing);
            crafting[0] = stickyStick;
            crafting[1] = diamond;
            RecipeType.processRecipeQueue();
            assertThat(Bukkit.craftItem(crafting, RebarTest.testWorld))
                    .isEqualTo(normalStick);
        }

        // With custom output
        {
            RecipeType.VANILLA_SHAPED.addRecipe(new ShapedRebarRecipe(
                    CraftingRecipeShape.builder()
                            .pattern(
                                    " s ",
                                    "sDs",
                                    " s "
                            )
                            .fuzzyIngredient('s', Material.STICK)
                            .fuzzyIngredient('D', diamond)
                            .build(),
                    FluidOrItem.of(stickyStick),
                    CraftingBookCategory.MISC,
                    "",
                    RebarTest.key("sticky_stick_shaped_custom_output"))
            );
            ItemStack[] crafting = {
                    nothing, normalStick, nothing,
                    normalStick, diamond, normalStick,
                    nothing, normalStick, nothing
            };
            RecipeType.processRecipeQueue();
            assertThat(Bukkit.craftItem(crafting, RebarTest.testWorld))
                    .isEqualTo(stickyStick);
        }
    }
}
