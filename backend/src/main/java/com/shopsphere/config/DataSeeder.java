package com.shopsphere.config;

import com.shopsphere.entity.*;
import com.shopsphere.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component @RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {
    private final CategoryRepository categories;
    private final BrandRepository brands;
    private final ProductRepository products;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    @Override
    public void run(String... args) {
        if (categories.count() > 0) {
            return;
        }
        List<Category> categoryList = List.of(
            category("Electronics"), category("Mobiles"), category("Computers"),
            category("Fashion"), category("Home and Kitchen"), category("Books"),
            category("Sports"), category("Beauty"));
        categories.saveAll(categoryList);
        List<Brand> brandList = List.of(brand("Nova"), brand("Aster"), brand("PixelPro"),
            brand("UrbanWear"), brand("Casa"), brand("BookNest"), brand("FitLine"), brand("Glow"));
        brands.saveAll(brandList);
        for (int i=1;i<=24;i++) {
            Category c=categoryList.get((i-1)%categoryList.size());
            String name=seedProductName(c.getName(), i);
            String brandName=name.substring(0, name.indexOf(' '));
            Brand b=brandList.stream().filter(candidate -> candidate.getName().equals(brandName))
                .findFirst().orElseThrow(() -> new IllegalStateException("No seed brand for " + name));
            BigDecimal price=BigDecimal.valueOf(499+(i*137)%50000).setScale(2);
            products.save(Product.builder().name(name)
                .description(seedProductDescription(c.getName(), i))
                .price(price).stock((i*7)%80+10)
                .active(true).category(c).brand(b)
                .imageUrl(seedProductImage(c.getName(), i)).build());
        }
        users.save(UserAccount.builder().name("ShopSphere Admin").email("admin@shopsphere.dev")
            .password(encoder.encode("Admin123!")).active(true).roles(Set.of("ROLE_ADMIN","ROLE_USER")).build());
        for (int i=1;i<=3;i++) users.save(UserAccount.builder().name("Demo Customer "+i)
            .email("customer"+i+"@shopsphere.dev").password(encoder.encode("Customer123!"))
            .active(true).roles(Set.of("ROLE_USER")).build());
    }
    private String seedProductName(String category, int id) {
        Map<String,List<String>> names = Map.of(
            "Electronics", List.of("Nova Essential Wireless Headphones","Aster Essential Bluetooth Speaker","PixelPro Essential Portable Projector"),
            "Mobiles", List.of("Nova Essential 5G Smartphone","Aster Essential Pro Mobile","PixelPro Essential Fold Phone"),
            "Computers", List.of("Nova Essential Ultrabook Laptop","Aster Essential Gaming Laptop","PixelPro Essential Desktop Monitor"),
            "Fashion", List.of("UrbanWear Essential Everyday Jacket","UrbanWear Essential Classic Sneakers","UrbanWear Essential Travel Backpack"),
            "Home and Kitchen", List.of("Casa Essential Kitchen Mixer","Casa Essential Ceramic Cookware Set","Casa Essential Air Fryer"),
            "Books", List.of("BookNest Essential Java Programming","BookNest Essential Leadership Guide","BookNest Essential Design Handbook"),
            "Sports", List.of("FitLine Essential Yoga Mat","FitLine Essential Running Shoes","FitLine Essential Resistance Kit"),
            "Beauty", List.of("Glow Essential Skincare Serum","Glow Essential Makeup Brush Set","Glow Essential Hydrating Cream"));
        List<String> options = names.getOrDefault(category, List.of(category+" Essential"));
        return options.get((id - 1) % options.size());
    }
    private String seedProductDescription(String category, int id) {
        return "A carefully selected " + category.toLowerCase() + " product with reliable quality, practical features, and everyday value.";
    }
    private String seedProductImage(String category, int id) {
        Map<String,List<String>> images = Map.of(
            "Electronics", List.of(
                "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=800&q=80",
                "https://images.unsplash.com/photo-1608043152269-423dbba4e7e1?auto=format&fit=crop&w=800&q=80",
                "https://live.staticflickr.com/3094/2784133799_67a56aac8c.jpg"),
            "Mobiles", List.of(
                "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?auto=format&fit=crop&w=800&q=80",
                "https://images.unsplash.com/photo-1598327105666-5b89351aff97?auto=format&fit=crop&w=800&q=80",
                "https://images.unsplash.com/photo-1556656793-08538906a9f8?auto=format&fit=crop&w=800&q=80"),
            "Computers", List.of(
                "https://images.unsplash.com/photo-1496181133206-80ce9b88a853?auto=format&fit=crop&w=800&q=80",
                "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=800&q=80",
                "https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=800&q=80"),
            "Fashion", List.of(
                "https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?auto=format&fit=crop&w=800&q=80",
                "https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=800&q=80",
                "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=800&q=80"),
            "Home and Kitchen", List.of(
                "https://images.unsplash.com/photo-1556911220-bff31c812dba?auto=format&fit=crop&w=800&q=80",
                "https://images.unsplash.com/photo-1556911164-1297abe8527c?auto=format&fit=crop&fm=jpg&ixlib=rb-4.1.0&q=80&w=800",
                "https://images.unsplash.com/photo-1695089028114-ce28248f0ab9?auto=format&fit=crop&fm=jpg&ixlib=rb-4.1.0&q=80&w=800"),
            "Books", List.of(
                "https://images.unsplash.com/photo-1544947950-fa07a98d237f?auto=format&fit=crop&w=800&q=80",
                "https://images.unsplash.com/photo-1495446815901-a7297e633e8d?auto=format&fit=crop&w=800&q=80",
                "https://images.unsplash.com/photo-1524995997946-a1c2e315a42f?auto=format&fit=crop&w=800&q=80"),
            "Sports", List.of(
                "https://images.unsplash.com/photo-1599058917212-d750089bc07e?auto=format&fit=crop&w=800&q=80",
                "https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=800&q=80",
                "https://images.unsplash.com/photo-1517836357463-d25dfeac3438?auto=format&fit=crop&w=800&q=80"),
            "Beauty", List.of(
                "https://images.unsplash.com/photo-1596462502278-27bfdc403348?auto=format&fit=crop&w=800&q=80",
                "https://images.unsplash.com/photo-1526045478516-99145907023c?auto=format&fit=crop&w=800&q=80",
                "https://images.unsplash.com/photo-1571781926291-c477ebfd024b?auto=format&fit=crop&w=800&q=80"));
        List<String> options = images.getOrDefault(category, List.of(
            "https://images.unsplash.com/photo-1441986300917-64674bd600d8?auto=format&fit=crop&w=800&q=80"));
        return options.get((id - 1) % options.size());
    }
    private Category category(String name) { return Category.builder().name(name).slug(name.toLowerCase().replace(' ','-')).build(); }
    private Brand brand(String name) { return Brand.builder().name(name).build(); }
}
