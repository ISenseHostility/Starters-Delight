package dev.startersdelight.recipe;

import com.google.gson.JsonObject;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;

/** Reads a recipe exactly like the game would and then turns it into our own kind. */
public final class ExtendingSerializer<B extends Recipe<?>, T extends B> implements RecipeSerializer<T> {
    private final RecipeSerializer<B> base;
    private final Function<B, T> extend;

    public ExtendingSerializer(RecipeSerializer<B> base, Function<B, T> extend) {
        this.base = base;
        this.extend = extend;
    }

    @Override
    public T fromJson(ResourceLocation id, JsonObject json) {
        return extend.apply(base.fromJson(id, json));
    }

    @Override
    public T fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
        return extend.apply(base.fromNetwork(id, buffer));
    }

    @Override
    public void toNetwork(FriendlyByteBuf buffer, T recipe) {
        base.toNetwork(buffer, recipe);
    }
}
