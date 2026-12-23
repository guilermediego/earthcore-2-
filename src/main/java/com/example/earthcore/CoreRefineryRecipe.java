package com.example.earthcore;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

public record CoreRefineryRecipe(
   CoreRefineryRecipe.Mode mode, Ingredient ingredient, int ingredientCount, int alloy, int water, int energyPerTick, int time, List<ItemStack> results
) implements Recipe<SingleRecipeInput> {
   public static final MapCodec<CoreRefineryRecipe> CODEC = RecordCodecBuilder.mapCodec(
      i -> i.group(
            CoreRefineryRecipe.Mode.CODEC.fieldOf("mode").forGetter(CoreRefineryRecipe::mode),
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(CoreRefineryRecipe::ingredient),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("ingredient_count", 1).forGetter(CoreRefineryRecipe::ingredientCount),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("alloy").forGetter(CoreRefineryRecipe::alloy),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("water").forGetter(CoreRefineryRecipe::water),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("energy_per_tick").forGetter(CoreRefineryRecipe::energyPerTick),
            ExtraCodecs.POSITIVE_INT.fieldOf("time").forGetter(CoreRefineryRecipe::time),
            ExtraCodecs.nonEmptyList(ItemStack.STRICT_CODEC.listOf()).fieldOf("results").forGetter(CoreRefineryRecipe::results)
         )
         .apply(i, CoreRefineryRecipe::new)
   );
   public static final StreamCodec<RegistryFriendlyByteBuf, CoreRefineryRecipe> STREAM_CODEC = StreamCodec.of(
      (buf, recipe) -> {
         CoreRefineryRecipe.Mode.STREAM_CODEC.encode(buf, recipe.mode);
         Ingredient.CONTENTS_STREAM_CODEC.encode(buf, recipe.ingredient);
         buf.writeVarInt(recipe.ingredientCount);
         buf.writeVarInt(recipe.alloy);
         buf.writeVarInt(recipe.water);
         buf.writeVarInt(recipe.energyPerTick);
         buf.writeVarInt(recipe.time);
         ItemStack.LIST_STREAM_CODEC.encode(buf, recipe.results);
      },
      buf -> new CoreRefineryRecipe(
         (CoreRefineryRecipe.Mode)CoreRefineryRecipe.Mode.STREAM_CODEC.decode(buf),
         (Ingredient)Ingredient.CONTENTS_STREAM_CODEC.decode(buf),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         (List<ItemStack>)ItemStack.LIST_STREAM_CODEC.decode(buf)
      )
   );

   public boolean matches(SingleRecipeInput input, Level level) {
      ItemStack stack = input.item();
      return this.ingredient.test(stack) && stack.getCount() >= this.ingredientCount;
   }

   public ItemStack assemble(SingleRecipeInput input, Provider registries) {
      return this.results.get(0).copy();
   }

   public boolean canCraftInDimensions(int width, int height) {
      return true;
   }

   public ItemStack getResultItem(Provider registries) {
      return this.results.get(0);
   }

   public NonNullList<Ingredient> getIngredients() {
      return NonNullList.of(Ingredient.EMPTY, new Ingredient[]{this.ingredient});
   }

   public boolean isSpecial() {
      return true;
   }

   public RecipeSerializer<?> getSerializer() {
      return (RecipeSerializer<?>)ModRecipes.CORE_REFINERY_SERIALIZER.get();
   }

   public RecipeType<?> getType() {
      return (RecipeType<?>)ModRecipes.CORE_REFINERY_TYPE.get();
   }

   public static enum Mode implements StringRepresentable {
      IRON_NICKEL("iron_nickel"),
      NIFE("nife");

      public static final Codec<CoreRefineryRecipe.Mode> CODEC = StringRepresentable.fromEnum(CoreRefineryRecipe.Mode::values);
      public static final StreamCodec<RegistryFriendlyByteBuf, CoreRefineryRecipe.Mode> STREAM_CODEC = ByteBufCodecs.VAR_INT
         .map(i -> values()[Math.floorMod(i, values().length)], Enum::ordinal)
         .cast();
      private final String name;

      private Mode(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }

      public CoreRefineryRecipe.Mode next() {
         return values()[(this.ordinal() + 1) % values().length];
      }

      public static CoreRefineryRecipe.Mode byName(String name) {
         for (CoreRefineryRecipe.Mode mode : values()) {
            if (mode.name.equals(name)) {
               return mode;
            }
         }

         return IRON_NICKEL;
      }
   }

   public static class Serializer implements RecipeSerializer<CoreRefineryRecipe> {
      public MapCodec<CoreRefineryRecipe> codec() {
         return CoreRefineryRecipe.CODEC;
      }

      public StreamCodec<RegistryFriendlyByteBuf, CoreRefineryRecipe> streamCodec() {
         return CoreRefineryRecipe.STREAM_CODEC;
      }
   }
}
