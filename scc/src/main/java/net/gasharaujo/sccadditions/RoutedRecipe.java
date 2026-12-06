package net.gasharaujo.sccadditions;

import de.scc.calculator.network.CraftStep;
import de.scc.calculator.network.CustomRecipe;

public interface RoutedRecipe {
    CustomRecipe sccAdditions$use(String category, String id, CraftStep step);
}
