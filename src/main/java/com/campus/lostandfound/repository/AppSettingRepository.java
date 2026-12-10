package com.campus.lostandfound.repository;

import com.campus.lostandfound.model.AppSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppSettingRepository extends JpaRepository<AppSetting, String> {}
