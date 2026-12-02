package com.yodo1.mas.reactnative;

import androidx.annotation.Nullable;

import com.facebook.react.BaseReactPackage;
import com.facebook.react.bridge.ModuleSpec;
import com.facebook.react.bridge.NativeModule;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.module.model.ReactModuleInfo;
import com.facebook.react.module.model.ReactModuleInfoProvider;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Yodo1MasPackage extends BaseReactPackage {

  @Nullable
  @Override
  public NativeModule getModule(String name, ReactApplicationContext context) {
    if (Yodo1MasModule.NAME.equals(name)) {
      return new Yodo1MasModule(context);
    }
    return null;
  }

  @Override
  public ReactModuleInfoProvider getReactModuleInfoProvider() {
    return () -> {
      Map<String, ReactModuleInfo> modules = new HashMap<>();
      modules.put(
          Yodo1MasModule.NAME,
          new ReactModuleInfo(
              Yodo1MasModule.NAME,
              Yodo1MasModule.NAME,
              /* canOverrideExistingModule */ false,
              /* needsEagerInit */ false,
              /* isCxxModule */ false,
              /* isTurboModule */ true));
      return modules;
    };
  }

  @Override
  protected List<ModuleSpec> getViewManagers(ReactApplicationContext context) {
    return Arrays.asList(
        ModuleSpec.viewManagerSpec(Yodo1MasBannerViewManager::new),
        ModuleSpec.viewManagerSpec(Yodo1MasNativeViewManager::new));
  }
}
