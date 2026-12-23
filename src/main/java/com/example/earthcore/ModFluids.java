package com.example.earthcore;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

// Liga de Ferro e Níquel: fluido próprio da dimensão Núcleo da Terra.
public class ModFluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, EarthCore.MODID);
    public static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, EarthCore.MODID);

    public static final DeferredHolder<FluidType, FluidType> IRON_NICKEL_ALLOY_TYPE = FLUID_TYPES.register(
            "iron_nickel_alloy",
            () -> new FluidType(FluidType.Properties.create()
                    .descriptionId("block.earthcore.iron_nickel_alloy")
                    .density(3000)
                    .viscosity(6000)
                    .temperature(1700)
                    .lightLevel(12)
                    .canExtinguish(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)));

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> IRON_NICKEL_ALLOY = FLUIDS.register(
            "iron_nickel_alloy", () -> new BaseFlowingFluid.Source(properties()));

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_IRON_NICKEL_ALLOY = FLUIDS.register(
            "flowing_iron_nickel_alloy", () -> new BaseFlowingFluid.Flowing(properties()));

    // Método (e não campo) para poder apontar para o bloco e o balde, registrados mais tarde.
    private static BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(IRON_NICKEL_ALLOY_TYPE, IRON_NICKEL_ALLOY, FLOWING_IRON_NICKEL_ALLOY)
                .block(ModBlocks.IRON_NICKEL_ALLOY)
                .bucket(ModItems.IRON_NICKEL_ALLOY_BUCKET)
                .slopeFindDistance(2)
                .levelDecreasePerBlock(1)
                .tickRate(30)
                .explosionResistance(100.0f);
    }
}
