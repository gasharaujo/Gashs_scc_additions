package net.gasharaujo.sccadditions.probe;

import de.scc.calculator.calc.StackKey;
import de.scc.calculator.compat.mekanism.MekChemicals;
import de.scc.calculator.network.CraftStep;
import de.scc.calculator.network.CustomProcessingCalculatorBlockEntity;
import de.scc.calculator.network.CustomRecipe;
import de.scc.calculator.network.NetworkCache;
import de.scc.calculator.network.SccRegistry;
import de.scc.calculator.network.SubstanceItem;
import java.util.ArrayList;
import java.util.List;
import net.gasharaujo.sccadditions.RecipeTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

@Mod("sccadditionsprobe")
public final class SccRecipeProbe {
    public SccRecipeProbe() {
        NeoForge.EVENT_BUS.addListener(this::verify);
    }

    private void verify(ServerStartedEvent event) {
        var level = event.getServer().overworld();
        var pos = new BlockPos(2, 80, 2);
        level.getChunk(pos);
        var controller = pos.west(2);
        var tank = pos.east();
        level.setBlockAndUpdate(controller, SccRegistry.CALCULATOR_CONTROLLER.get().defaultBlockState());
        level.setBlockAndUpdate(pos.west(), SccRegistry.CABLE.get().defaultBlockState());
        var block = SccRegistry.CUSTOM_PROCESSING_CALCULATORS.values().iterator().next().get();
        level.setBlockAndUpdate(pos, block.defaultBlockState().trySetValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(tank, SccRegistry.CHEMICAL_STORAGES.values().iterator().next().get().defaultBlockState());
        var calculator = (CustomProcessingCalculatorBlockEntity) level.getBlockEntity(pos);
        require(calculator != null, "custom calculator placed");
        require(calculator.machinePos().equals(tank), "calculator faces its chemical tank");

        calculator.setModules(4);
        var oak = StackKey.of(Items.OAK_PLANKS);
        var birch = StackKey.of(Items.BIRCH_PLANKS);
        var unrelated = StackKey.of(Items.STONE);
        var output = StackKey.of(Items.DIAMOND);
        var tagged = RecipeTags.withTag(oak, "minecraft:planks");
        var hydrogen = SubstanceItem.chemicalKey("mekanism:hydrogen");
        var oxygen = SubstanceItem.chemicalKey("mekanism:oxygen");
        require(MekChemicals.loaded() && hydrogen != null && oxygen != null, "Mekanism chemical registry");

        var item = new CustomRecipe.In(tagged, 2, true);
        var inputGas = new CustomRecipe.In(hydrogen, 234, true);
        var recipe = new CustomRecipe(List.of(new CustomRecipe.Out(output, 1)), List.of(item, inputGas), List.of());
        var decoded = CustomRecipe.decode(recipe.encode());
        require(decoded != null && RecipeTags.tag(decoded.inputs().getFirst().item()).equals("minecraft:planks"), "tag survives disk codec");
        require(decoded.chemicalNotes().get("mekanism:hydrogen") == 234, "chemical amount survives disk codec");
        require(calculator.setRecipe(0, decoded), "pattern can be stored");

        var category = calculator.customCategory();
        String id = calculator.recipeId(0);
        var bookRecipe = decoded.toSccRecipe(category, id);
        require(bookRecipe.inputs().getFirst().options().containsAll(List.of(oak, birch)), "datapack tag expands into actual alternatives");
        require(!bookRecipe.inputs().getFirst().options().contains(unrelated), "unrelated item is excluded");
        var step = step(calculator, output, birch, 2);
        require(RecipeTags.bind(decoded, step).inputs().getFirst().item().equals(birch), "bind chosen alternative for routing");
        require(RecipeTags.bind(decoded, step(calculator, output, unrelated, 2)) == null, "reject wrong item");
        require(RecipeTags.bind(decoded, step(calculator, output, birch, 1)) == null, "reject wrong count");
        NetworkCache.invalidate(level);
        require(CustomProcessingCalculatorBlockEntity.checkPlan(List.of(step), calculator.network()) == null, "server accepts tagged custom pattern");
        require(CustomProcessingCalculatorBlockEntity.checkPlan(List.of(step(calculator, output, unrelated, 2)), calculator.network()) != null,
            "server rejects invalid tagged plan");
        calculator.runCap(step);

        var full = new ArrayList<CustomRecipe.In>();
        for (int i = 0; i < 18; i++) full.add(new CustomRecipe.In(oak, 1, true));
        full.add(inputGas);
        full.add(new CustomRecipe.In(oxygen, 86_400, true));
        var gasRecipe = new CustomRecipe(List.of(new CustomRecipe.Out(oxygen, 86_400)), full, List.of());
        var decodedGas = CustomRecipe.decode(gasRecipe.encode());
        require(decodedGas != null && decodedGas.inputs().size() == 20 && decodedGas.main().item().equals(oxygen)
            && decodedGas.chemicalNotes().get("mekanism:oxygen") == 86_400,
            "18 item inputs plus 2 chemicals and chemical output survive disk codec");
        long inserted = calculator.pushChemical("mekanism:hydrogen", 234, false);
        require(inserted == 234, "SCC inserts the recipe chemical into its facing tank");
        SccStorageChecks.verify(level, pos.offset(5, 0, 5));
        System.out.println("[scc-additions-probe] PASS tag codec, planner, order validation, routing and chemical tank insertion");
    }

    private CraftStep step(CustomProcessingCalculatorBlockEntity calculator, StackKey output, StackKey input, int count) {
        return new CraftStep(calculator.recipeId(0), calculator.customCategory(), output, 1, 1,
            List.of(new CraftStep.Ing(input, count, true)), "", List.of(),
            List.of(new CraftStep.Chem("mekanism:hydrogen", 234)), 1, 0);
    }

    private void require(boolean condition, String message) {
        if (!condition) throw new AssertionError("[scc-additions-probe] " + message);
    }
}
