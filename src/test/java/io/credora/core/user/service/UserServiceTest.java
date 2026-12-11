package io.credora.core.user.service;

import io.credora.core.common.exception.InvalidSearchCriteriaException;
import io.credora.core.common.exception.ResourceNotFoundException;
import io.credora.core.user.dto.UserSearch;
import io.credora.core.user.mapper.UserMapper;
import io.credora.core.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.PageRequest;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class UserServiceTest {

    private final UserRepository repository = mock(UserRepository.class);
    private final UserService service = new UserService(repository, Mappers.getMapper(UserMapper.class));

    @Test
    void refusesToSearchWithoutAnIdentifier() {
        var emptySearch = new UserSearch(null, null, null, null);
        assertThatThrownBy(() -> service.search(emptySearch, PageRequest.ofSize(20)))
                .isInstanceOf(InvalidSearchCriteriaException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void reportsMissingCustomerAsResourceNotFound() {
        assertThatThrownBy(() -> service.get(999))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Customer does not exist.");
    }
}
