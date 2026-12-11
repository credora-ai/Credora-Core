package io.credora.core.user.mapper;

import io.credora.core.user.dto.UserResponse;
import io.credora.core.user.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UserMapper {

    UserResponse toResponse(User entity);
}
