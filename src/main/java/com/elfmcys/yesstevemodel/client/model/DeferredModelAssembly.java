package com.elfmcys.yesstevemodel.client.model;

import com.elfmcys.yesstevemodel.resource.models.Metadata;
import com.elfmcys.yesstevemodel.client.gui.metadata.ModelDisplayAssets;
import com.elfmcys.yesstevemodel.model.format.ServerModelInfo;
import com.elfmcys.yesstevemodel.client.gui.ModelMetadataPresenter;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;

/** Metadata is immediately available. Geometry and textures are built on first use. */
public final class DeferredModelAssembly extends ModelAssembly {
    private java.util.function.Supplier<ModelAssembly> loader;
    private ModelAssembly resolved;
    private boolean auth;
    private final Map<String, Map<String, String>> translations = new java.util.HashMap<>();

    @Override
    public Map<String, Map<String, String>> translations() { return translations; }

    @Override
    public synchronized boolean isAuthModel() { return auth; }

    @Override
    public synchronized void setAuthModel(boolean value) {
        auth = value;
        if (resolved != null) resolved.setAuthModel(value);
    }


    public DeferredModelAssembly(com.elfmcys.yesstevemodel.resource.pojo.RawYsmModel raw, boolean auth, java.util.function.Supplier<ModelAssembly> loader) {
        super(null, Map.of(), Map.of(), null, com.elfmcys.yesstevemodel.resource.YSMClientMapper.buildModelInfo(raw), null, List.of());
        this.auth = auth;
        raw.languageFiles.forEach((lang, file) -> translations.put(lang, file.data));
        this.loader = loader;
    }

    private synchronized ModelAssembly resolve() {
        if (resolved == null) {
            resolved = loader.get();
            resolved.setAuthModel(auth);
            loader = null;
        }
        return resolved;
    }

    @Override
    public PlayerModelBundle getAnimationBundle() { return resolve().getAnimationBundle(); }

    @Override
    public ModelResourceBundle getExpressionCache() { return resolve().getExpressionCache(); }

    @Override
    public Map<ResourceLocation, ProjectileModelBundle> getProjectileModels() { return resolve().getProjectileModels(); }

    @Override
    public Map<ResourceLocation, VehicleModelBundle> getVehicleModels() { return resolve().getVehicleModels(); }

    @Override
    public ModelDisplayAssets getTextureRegistry() { return resolve().getTextureRegistry(); }

    @Override
    public synchronized List<AbstractTexture> getTextures() {
        return resolved == null ? List.of() : resolved.getTextures();
    }
}
