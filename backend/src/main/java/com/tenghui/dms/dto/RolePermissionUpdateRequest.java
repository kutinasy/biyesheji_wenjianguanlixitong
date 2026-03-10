package com.tenghui.dms.dto;

import java.util.List;
import lombok.Data;

@Data
public class RolePermissionUpdateRequest {
    private List<Long> permissionIds;
}

