
package com.template.spring_service_template.infrastructureShared.filesystem.contract;

import com.template.spring_service_template.infrastructureShared.filesystem.model.FileStorageRequest;
import com.template.spring_service_template.infrastructureShared.filesystem.model.StoredFile;

import java.io.InputStream;

public interface FileStorage {

    StoredFile store(FileStorageRequest request);

    InputStream open(String storageKey);

    boolean exists(String storageKey);

    void delete(String storageKey);
}
