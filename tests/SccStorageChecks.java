package net.gasharaujo.sccadditions.probe;

import de.scc.calculator.calc.StackKey;
import de.scc.calculator.compat.mekanism.MekChemicals;
import de.scc.calculator.network.SccChemicalStore;
import de.scc.calculator.network.SccEnergyStore;
import de.scc.calculator.network.SccFluidStore;
import de.scc.calculator.network.SccItemStore;
import de.scc.calculator.network.SccRegistry;
import de.scc.calculator.network.SccSoulStore;
import de.scc.calculator.network.SccSourceStore;
import de.scc.calculator.network.SccStorageBlockEntity;
import de.scc.calculator.network.StorageTier;
import java.util.HashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

final class SccStorageChecks {
    private static final int SLOT_MAX = Integer.MAX_VALUE;
    private static final String OXYGEN = "mekanism:oxygen";

    private SccStorageChecks() {}

    static void verify(ServerLevel level, BlockPos position) {
        items(level, position);
        chemicals(level, position.east(2));
        fluids(level);
        counters();
        System.out.println("[scc-additions-storage] PASS items, fluids, chemicals, FE, Source and souls");
    }

    private static void items(ServerLevel level, BlockPos position) {
        var block = SccRegistry.ITEM_STORAGES.get(StorageTier.SINGULARITY).get();
        level.setBlockAndUpdate(position, block.defaultBlockState());
        var storage = (SccStorageBlockEntity) level.getBlockEntity(position);
        var items = (SccItemStore) storage.handler();
        var template = new ItemStack(Items.COBBLESTONE);
        var stack = template.copyWithCount(SLOT_MAX - 3);
        var overflow = template.copyWithCount(10);
        require(storage.insert(stack, false).isEmpty(), "Singularity accepts a nearly full slot");
        require(storage.insert(overflow, true).isEmpty() && items.stored() == SLOT_MAX - 3,
            "simulated network insertion crosses the boundary without writing");
        require(storage.insert(overflow, false).isEmpty(), "network insertion overflows to another slot");
        require(items.getStackInSlot(0).getCount() == SLOT_MAX && items.getStackInSlot(1).getCount() == 7,
            "the first slot tops up and the next slot retains the remainder");
        require(storage.automationItems().insertItem(1, template.copyWithCount(9), false).isEmpty(),
            "external automation can continue adding to the second slot");
        require(items.countOf(template) == (long) SLOT_MAX + 16, "exact item count spans duplicate slots");
        require(storage.itemSummary().getFirst().count() == (long) SLOT_MAX + 16, "storage UI summary includes both slots");
        require(items.indexConsistent(), "stock indexes include all slots");

        var restored = new SccItemStore(-1, () -> {});
        restored.load(items.save(level.registryAccess()), level.registryAccess());
        require(restored.stored() == items.stored() && restored.indexConsistent(), "all overflow survives save and load");
        require(restored.take(StackKey.of(template), ItemStack.EMPTY, SLOT_MAX, false).getCount() == SLOT_MAX,
            "the SCC can withdraw a full slot");
        require(restored.countOf(template) == 16 && restored.indexConsistent(), "removal keeps the other slot indexed");
        require(restored.insertAnywhere(template.copyWithCount(2), false).isEmpty() && restored.types() == 1,
            "insertion reuses the leftover slot");

        var bounded = new SccItemStore((long) SLOT_MAX + 5, () -> {});
        bounded.limitPerKind(() -> (long) SLOT_MAX + 2);
        require(bounded.insertAnywhere(template.copyWithCount(SLOT_MAX), false).isEmpty(), "custom item capacity is applied");
        require(bounded.insertAnywhere(overflow, false).getCount() == 8, "aggregate per-variant limit spans slots");
        var named = template.copyWithCount(10);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Other variant"));
        require(bounded.insertAnywhere(named, false).getCount() == 7 && bounded.room() == 0,
            "other variants stay separate and share the total capacity");
        var downgraded = new SccItemStore(64, () -> {});
        downgraded.load(bounded.save(level.registryAccess()), level.registryAccess());
        require(downgraded.stored() == bounded.stored() && downgraded.room() == 0,
            "loading stock after a capacity change keeps all the items");
    }

    private static void chemicals(ServerLevel level, BlockPos position) {
        var block = SccRegistry.CHEMICAL_STORAGES.get(StorageTier.BASIC).get();
        level.setBlockAndUpdate(position, block.defaultBlockState());
        var storage = (SccStorageBlockEntity) level.getBlockEntity(position);
        long capacity = storage.grade().perChemicalTank();
        require(capacity > 0 && capacity < Long.MAX_VALUE - 12, "test tier has a finite chemical tank");
        require(storage.fillChemical(OXYGEN, capacity + 7, true) == capacity + 7 && storage.countChemical(OXYGEN) == 0,
            "chemical simulation crosses the tank boundary without writing");
        require(storage.fillChemical(OXYGEN, capacity + 7, false) == capacity + 7,
            "SCC Chemical Storage fills multiple tanks for the same gas");
        Object external = storage.automationChemicals();
        require(MekChemicals.insertTank(external, 2, OXYGEN, 5, false) == 5,
            "external chemical capability accepts the same gas in a free tank");
        require(storage.countChemical(OXYGEN) == capacity + 12, "network stock includes all gas tanks");

        require(storage.drainChemical(OXYGEN, capacity + 9, true) == capacity + 9
            && storage.countChemical(OXYGEN) == capacity + 12, "simulated draining reads multiple tanks");
        require(storage.drainChemical(OXYGEN, capacity + 9, false) == capacity + 9
            && storage.countChemical(OXYGEN) == 3, "draining can span multiple tanks");
        storage.setVoidPerKind(true);
        require(storage.fillChemical(OXYGEN, capacity + 7, false) == capacity + 7 && storage.countChemical(OXYGEN) == capacity,
            "explicit one-tank void mode still discards the excess");

        var multi = new SccChemicalStore(3, 10, () -> {});
        require(multi.insert(OXYGEN, 34, false) == 30, "chemical storage respects its configured number of tanks");
        var restored = new SccChemicalStore(3, 10, () -> {});
        restored.load(multi.save());
        var totals = new HashMap<String, Long>();
        restored.collect(totals);
        require(restored.usedTanks() == 3 && restored.amountAt(1) == 10 && totals.get(OXYGEN) == 30,
            "save and reload preserve separate chemical tanks and aggregate stock");
        require(restored.drain(OXYGEN, 12, false) == 12 && restored.insert(OXYGEN, 12, false) == 12,
            "chemical insertion reuses partially full tanks");

        var unlimited = new SccChemicalStore(-1, -1, () -> {});
        require(unlimited.insert(OXYGEN, (long) SLOT_MAX + 1, false) == (long) SLOT_MAX + 1,
            "unlimited chemical tanks accept more than an integer of one gas");
    }

    private static void fluids(ServerLevel level) {
        var fluid = new SccFluidStore(-1, -1, () -> {});
        require(fluid.fill(new FluidStack(Fluids.WATER, SLOT_MAX - 2), FluidAction.EXECUTE) == SLOT_MAX - 2,
            "fill a Singularity fluid tank near its per-tank limit");
        var overflow = new FluidStack(Fluids.WATER, 8);
        require(fluid.fill(overflow, FluidAction.SIMULATE) == 8 && fluid.usedTanks() == 1, "simulate fluid overflow");
        require(fluid.fill(overflow, FluidAction.EXECUTE) == 8 && fluid.getFluidInTank(1).getAmount() == 6,
            "the same liquid continues into another tank");
        var restored = new SccFluidStore(-1, -1, () -> {});
        restored.load(fluid.save(level.registryAccess()), level.registryAccess());
        require(restored.totalAmount() == (long) SLOT_MAX + 6 && restored.usedTanks() == 2,
            "fluid overflow survives reload");
    }

    private static void counters() {
        var energy = new SccEnergyStore(-1, () -> {});
        var source = new SccSourceStore(-1, () -> {});
        var souls = new SccSoulStore(-1, () -> {});
        require(energy.receiveEnergy(SLOT_MAX, false) == SLOT_MAX && energy.receiveEnergy(5, false) == 5
            && energy.storedExact() == (long) SLOT_MAX + 5, "energy keeps accepting FE past an integer");
        require(source.receive(SLOT_MAX, false) == SLOT_MAX && source.receive(5, false) == 5
            && source.stored() == (long) SLOT_MAX + 5, "Source keeps accepting past an integer");
        require(souls.receive(SLOT_MAX, false) == SLOT_MAX && souls.receive(5, false) == 5
            && souls.stored() == (long) SLOT_MAX + 5, "Soul Storage keeps accepting past an integer");
    }

    private static void require(boolean condition, String check) {
        if (!condition) throw new AssertionError("[scc-additions-storage] " + check);
    }
}
