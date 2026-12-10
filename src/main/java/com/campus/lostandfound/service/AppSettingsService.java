package com.campus.lostandfound.service;

import com.campus.lostandfound.model.AppSetting;
import com.campus.lostandfound.repository.AppSettingRepository;
import org.springframework.stereotype.Service;

@Service
public class AppSettingsService {
    private final AppSettingRepository repository;

    public AppSettingsService(AppSettingRepository repository) {
        this.repository = repository;
    }

    public int getInt(String key, int defaultValue) {
        return repository.findById(key).map(setting -> {
            try {
                return Integer.parseInt(setting.getSettingValue());
            } catch (NumberFormatException ignored) {
                return defaultValue;
            }
        }).orElse(defaultValue);
    }

    public void setInt(String key, int value) {
        repository.save(new AppSetting(key, Integer.toString(value)));
    }
}
