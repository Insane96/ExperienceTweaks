package insane96mcp.experiencetweaks;

import com.mojang.logging.LogUtils;
import insane96mcp.experiencetweaks.module.ETModules;
import insane96mcp.experiencetweaks.module.anvil.anvilrepair.AnvilBetterRepair;
import insane96mcp.experiencetweaks.module.anvil.anvilrepair.AnvilRepairReloadListener;
import insane96mcp.experiencetweaks.network.NetworkHandler;
import insane96mcp.insanelib.setup.ILModConfig;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import org.slf4j.Logger;

@Mod(ExperienceTweaks.MOD_ID)
public class ExperienceTweaks {
    public static final String MOD_ID = "experiencetweaks";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static ILModConfig CONFIG;
    public static ILModConfig COMMON_CONFIG;

    public ExperienceTweaks(IEventBus eventBus, ModContainer modContainer) {
        ETModules.init(eventBus);
        CONFIG = new ILModConfig(MOD_ID, ModConfig.Type.SERVER, eventBus, ExperienceTweaks.class.getClassLoader());
        modContainer.registerConfig(ModConfig.Type.SERVER, CONFIG.spec);
        COMMON_CONFIG = new ILModConfig(MOD_ID, ModConfig.Type.COMMON, eventBus, ExperienceTweaks.class.getClassLoader());
        modContainer.registerConfig(ModConfig.Type.COMMON, COMMON_CONFIG.spec);

        eventBus.addListener(NetworkHandler::register);
        NeoForge.EVENT_BUS.addListener((AddServerReloadListenersEvent event) -> event.addListener(location("anvil_repairs"), AnvilRepairReloadListener.INSTANCE));
        AnvilBetterRepair.RECIPE_SERIALIZERS.register(eventBus);
    }

    public static Identifier location(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
