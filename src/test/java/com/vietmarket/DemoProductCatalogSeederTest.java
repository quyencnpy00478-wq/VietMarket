package com.vietmarket;

import com.vietmarket.config.DemoProductCatalogSeeder;
import com.vietmarket.entity.*;
import com.vietmarket.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DemoProductCatalogSeederTest {
    private final ProductRepository products = mock(ProductRepository.class);
    private final ProductInformationRepository info = mock(ProductInformationRepository.class);
    private final CategoryRepository categories = mock(CategoryRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final RoleRepository roles = mock(RoleRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final DemoProductCatalogSeeder seeder = new DemoProductCatalogSeeder(products, info, categories, users, roles, encoder);
    private final Set<String> keys = new HashSet<>();

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(seeder, "enabled", true);
        User seller = new User();
        seller.setRole(new Role("CUSTOMER", "Customer"));
        seller.setEnabled(true);
        seller.setSellingApproved(true);
        when(users.findByEmail("seller.demo@example.com")).thenReturn(Optional.of(seller));
        when(categories.findAll()).thenReturn(List.of());
        when(categories.save(any(Category.class))).thenAnswer(i -> i.getArgument(0));
        when(products.existsByDemoCatalogKey(anyString())).thenAnswer(i -> keys.contains(i.getArgument(0)));
        when(products.saveAndFlush(any(Product.class))).thenAnswer(i -> {
            Product p = i.getArgument(0);
            assertTrue(keys.add(p.getDemoCatalogKey()), "Duplicate catalog key");
            assertEquals(ProductStatus.AVAILABLE, p.getStatus());
            assertFalse(p.getImages().isEmpty());
            return p;
        });
    }

    @Test
    void fillsMissingCatalogAndDoesNotDuplicateOnRestart() throws Exception {
        keys.add("SP001");
        seeder.run();
        assertEquals(50, keys.size());
        verify(products, times(49)).saveAndFlush(any(Product.class));
        verify(info, times(49)).save(any(ProductInformation.class));
        seeder.run();
        assertEquals(50, keys.size());
        verify(products, times(49)).saveAndFlush(any(Product.class));
    }

    @Test
    void disabledSeederDoesNotTouchDatabase() throws Exception {
        ReflectionTestUtils.setField(seeder, "enabled", false);
        seeder.run();
        verifyNoInteractions(products, info, categories, users, roles, encoder);
    }
}
