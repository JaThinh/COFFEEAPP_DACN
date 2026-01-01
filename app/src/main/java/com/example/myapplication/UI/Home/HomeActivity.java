package com.example.myapplication.UI.Home;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.viewpager2.widget.ViewPager2;

import com.example.myapplication.R;
import com.example.myapplication.UI.Cart.CartActivity;
import com.example.myapplication.UI.Detail.ProductDetailActivity;
import com.example.myapplication.UI.profile.ProfileActivity;
import com.example.myapplication.UI.settings.SettingsActivity;
import com.example.myapplication.UI.support.ChatbotActivity;
import com.example.myapplication.UI.support.SupportActivity;
import com.example.myapplication.adapter.CategoryAdapter;
import com.example.myapplication.adapter.ProductGridAdapter;
import com.example.myapplication.adapter.SearchSuggestionAdapter;
import com.example.myapplication.adapter.SliderAdapter;
import com.example.myapplication.manager.CartManager;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.Product;
import com.example.myapplication.model.ProductGrid;
import com.example.myapplication.model.Slider;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import me.relex.circleindicator.CircleIndicator3;

public class HomeActivity extends AppCompatActivity implements 
        ProductGridAdapter.OnProductGridClickListener, 
        SliderAdapter.OnSliderClickListener, 
        SearchSuggestionAdapter.OnSuggestionClickListener, 
        CategoryAdapter.OnCategoryClickListener {

    private SwipeRefreshLayout swipeRefreshLayout;
    private ViewPager2 bannerViewPager;
    private RecyclerView productRecyclerView;
    private RecyclerView categoryRecyclerView;
    private RecyclerView searchSuggestionsRecyclerView;
    private CircleIndicator3 indicator;
    private Handler sliderHandler = new Handler(Looper.getMainLooper());
    private SearchView searchView;
    private ShimmerFrameLayout shimmerViewContainer;
    private NestedScrollView mainContentScroll;
    private BottomNavigationView bottomNavigationView;
    private FloatingActionButton fabCart;
    
    private ImageView ivCart;
    private ImageView ivNotification;
    private TextView tvCartCount;
    private TextView tvWelcomeMessage;

    private SliderAdapter sliderAdapter;
    private ProductGridAdapter productGridAdapter;
    private SearchSuggestionAdapter searchSuggestionAdapter;
    private CategoryAdapter categoryAdapter;

    private List<Slider> sliderList;
    private List<ProductGrid> allProductsList;
    private List<String> suggestionList;
    private List<Category> categoryList;

    // Realtime Firebase listeners
    private DatabaseReference categoryRefActive;
    private ValueEventListener categoryListener;
    private DatabaseReference productRefActive;
    private ValueEventListener productListener;

    private final Runnable sliderRunnable = new Runnable() {
        @Override
        public void run() {
            if (sliderList != null && !sliderList.isEmpty() && bannerViewPager.getCurrentItem() == sliderList.size() - 1) {
                bannerViewPager.setCurrentItem(0);
            } else {
                bannerViewPager.setCurrentItem(bannerViewPager.getCurrentItem() + 1);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        initViews();
        initEvents(); 
        setupSwipeToRefresh();
        setupBottomNavigation();
        setupSearch();
        loadAndDisplayData();
        
        CartManager.getInstance().getCartItemsLiveData().observe(this, cartItems -> {
            int cartCount = cartItems != null ? cartItems.size() : 0;
            updateCartCount(cartCount);
        });
    }

    private void initViews() {
        swipeRefreshLayout = findViewById(R.id.swipe_refresh_layout);
        bannerViewPager = findViewById(R.id.bannerViewPager);
        indicator = findViewById(R.id.banner_indicator);
        tvWelcomeMessage = findViewById(R.id.tv_welcome_message);
        productRecyclerView = findViewById(R.id.recycler_view_products);
        categoryRecyclerView = findViewById(R.id.recycler_view_categories);
        searchView = findViewById(R.id.search_view);
        bottomNavigationView = findViewById(R.id.bottom_navigation_bar);
        fabCart = findViewById(R.id.fab_cart);
        searchSuggestionsRecyclerView = findViewById(R.id.recycler_view_search_suggestions);
        shimmerViewContainer = findViewById(R.id.shimmer_view_container);
        mainContentScroll = findViewById(R.id.main_content_scroll);
        
        ivCart = findViewById(R.id.iv_cart);
        ivNotification = findViewById(R.id.iv_notification);
        tvCartCount = findViewById(R.id.tv_cart_count);

        productRecyclerView.setLayoutManager(new GridLayoutManager(this, 2));
        productRecyclerView.setHasFixedSize(true);
        productRecyclerView.setNestedScrollingEnabled(false); 

        allProductsList = new ArrayList<>();
        productGridAdapter = new ProductGridAdapter(new ArrayList<>(), this);
        productRecyclerView.setAdapter(productGridAdapter);
        
        fabCart.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, CartActivity.class)));
        
        FloatingActionButton fabChat = findViewById(R.id.fab_chat);
        fabChat.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, ChatbotActivity.class)));

        FloatingActionButton fabAI = findViewById(R.id.fab_ai_recommend);
        fabAI.setOnClickListener(v -> getAIRecommendation());
    }

    private void initEvents() {
        if (ivCart != null) {
            ivCart.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, CartActivity.class)));
        }

        if (ivNotification != null) {
            ivNotification.setOnClickListener(v -> Toast.makeText(HomeActivity.this, "Bạn chưa có thông báo mới nào", Toast.LENGTH_SHORT).show());
        }
    }

    private void loadAndDisplayData() {
        shimmerViewContainer.startShimmer();
        shimmerViewContainer.setVisibility(View.VISIBLE);
        mainContentScroll.setVisibility(View.GONE);

        setupSlider();
        setupCategoryRecycler();
        // Tải dữ liệu thật từ Firebase (realtime)
        attachCategoryListener();
        attachProductListener();

        // Không seed dữ liệu giả lên Firebase nữa
        
        swipeRefreshLayout.setRefreshing(false);
    }

    private void setupSlider() {
        sliderList = new ArrayList<>();
        sliderList.add(new Slider("https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145044/banner_khuyenmai1_qcldu8.png", "Khuyến mãi 1"));
        sliderList.add(new Slider("https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145043/banner_khuyenmai2_cz6fjg.png", "Khuyến mãi 2"));
        sliderList.add(new Slider("https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145044/banner_khuyenmai3_ejs4ki.png", "Khuyến mãi 3"));
        sliderList.add(new Slider("https://res.cloudinary.com/dqdexwjxg/image/upload/v1766145043/banner_khuyenmai5_ktqxnw.png", "Khuyến mãi 5"));

        sliderAdapter = new SliderAdapter(this, sliderList, this);
        bannerViewPager.setAdapter(sliderAdapter);
        indicator.setViewPager(bannerViewPager);
        
        bannerViewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                sliderHandler.removeCallbacks(sliderRunnable);
                sliderHandler.postDelayed(sliderRunnable, 3000);
            }
        });
    }

    private void setupCategoryRecycler() {
        categoryList = new ArrayList<>();
        // Thêm mục "Tất cả" mặc định
        categoryList.add(new Category("ALL", "Tất cả", ""));

        categoryAdapter = new CategoryAdapter(this, categoryList, this);
        categoryRecyclerView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        categoryRecyclerView.setAdapter(categoryAdapter);
    }

    private void attachCategoryListener() {
        DatabaseReference primary = FirebaseDatabase.getInstance().getReference("categories");
        DatabaseReference fallback = FirebaseDatabase.getInstance().getReference("category");

        // Chọn ref hoạt động một lần, sau đó add realtime listener
        primary.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                detachListener(categoryRefActive, categoryListener);
                categoryRefActive = (snapshot.exists() && snapshot.hasChildren()) ? primary : fallback;
                categoryListener = new ValueEventListener() {
                    @Override public void onDataChange(@NonNull DataSnapshot s) { bindCategories(s); }
                    @Override public void onCancelled(@NonNull DatabaseError error) { }
                };
                categoryRefActive.addValueEventListener(categoryListener);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) { /* ignore */ }
        });
    }

    private void bindCategories(@NonNull DataSnapshot snapshot) {
        // Giữ lại phần tử đầu tiên là "Tất cả"
        Category all = categoryList.isEmpty() ? new Category("ALL", "Tất cả", "") : categoryList.get(0);
        categoryList.clear();
        categoryList.add(all);
        for (DataSnapshot child : snapshot.getChildren()) {
            Category c = child.getValue(Category.class);
            if (c != null) {
                c.setId(child.getKey());
                if (c.getName() == null || c.getName().trim().isEmpty()) continue;
                categoryList.add(c);
            }
        }
        if (categoryAdapter != null) categoryAdapter.notifyDataSetChanged();
    }

    private void filterProductsByCategoryIdOrName(String categoryId, String categoryName) {
        List<ProductGrid> filteredList;
        boolean showAll = categoryId == null || "ALL".equals(categoryId) || (categoryName != null && categoryName.equals("Tất cả"));
        if (showAll) {
            filteredList = new ArrayList<>(allProductsList);
        } else {
            filteredList = allProductsList.stream()
                    .filter(p -> {
                        String pid = p.getCategoryId();
                        if (pid != null && !pid.isEmpty()) {
                            return categoryId.equals(pid);
                        }
                        // Fallback legacy: match by category name if no ID present on item
                        return categoryName != null && categoryName.equals(p.getCategory());
                    })
                    .collect(Collectors.toList());
        }
        productGridAdapter.setProducts(filteredList);
    }

    private void attachProductListener() {
        allProductsList.clear();
        DatabaseReference primary = FirebaseDatabase.getInstance().getReference("products");
        DatabaseReference fallback = FirebaseDatabase.getInstance().getReference("Products");

        primary.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                detachListener(productRefActive, productListener);
                productRefActive = (snapshot.exists() && snapshot.hasChildren()) ? primary : fallback;
                productListener = new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        allProductsList.clear();
                        for (DataSnapshot data : snapshot.getChildren()) {
                            Product p = data.getValue(Product.class);
                            if (p == null) continue;
                            if (p.getId() == null) p.setId(data.getKey());

                            String name = safe(p.getName());
                            String desc = safe(p.getDescription());
                            double price = p.getPrice();
                            String image = p.getProductImageUrl();

                            String categoryName = safe(p.getCategoryName());
                            if (categoryName.isEmpty()) {
                                String tmp = data.child("category").getValue(String.class);
                                categoryName = safe(tmp);
                            }
                            ProductGrid grid = new ProductGrid(name, desc, price, image, categoryName.isEmpty()?"Tất cả":categoryName);
                            grid.setId(p.getId());
                            // Prefer categoryId when available for robust filtering
                            if (p.getCategoryId() != null && !p.getCategoryId().trim().isEmpty()) {
                                grid.setCategoryId(p.getCategoryId().trim());
                            }
                            allProductsList.add(grid);
                        }
                        productGridAdapter.setProducts(allProductsList);
                        shimmerViewContainer.stopShimmer();
                        shimmerViewContainer.setVisibility(View.GONE);
                        mainContentScroll.setVisibility(View.VISIBLE);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {
                        shimmerViewContainer.stopShimmer();
                        shimmerViewContainer.setVisibility(View.GONE);
                        mainContentScroll.setVisibility(View.VISIBLE);
                    }
                };
                productRefActive.addValueEventListener(productListener);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) { /* ignore */ }
        });
    }
    
    // Helper
    private String safe(String v) { return v == null ? "" : v.trim(); }

    private void setupSwipeToRefresh() {
        swipeRefreshLayout.setOnRefreshListener(this::loadAndDisplayData);
        swipeRefreshLayout.setColorSchemeResources(R.color.brown_500, R.color.brown_700, R.color.orange_500);
    }

    private void setupBottomNavigation() {
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) return true;
            if (itemId == R.id.nav_menu) {
                mainContentScroll.smoothScrollTo(0, productRecyclerView.getTop());
                return true;
            }
            if (itemId == R.id.nav_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                return true;
            }
            if (itemId == R.id.nav_settings) {
                startActivity(new Intent(this, SettingsActivity.class));
                return true;
            }
            if (itemId == R.id.nav_support) {
                startActivity(new Intent(this, SupportActivity.class));
                return true;
            }
            return false;
        });
    }

    private void setupSearch() {
        searchSuggestionsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        suggestionList = new ArrayList<>();
        searchSuggestionAdapter = new SearchSuggestionAdapter(suggestionList, this);
        searchSuggestionsRecyclerView.setAdapter(searchSuggestionAdapter);

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                performSearch(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (newText.length() > 0) {
                    searchSuggestionsRecyclerView.setVisibility(View.VISIBLE);
                    filterSuggestions(newText);
                } else {
                    searchSuggestionsRecyclerView.setVisibility(View.GONE);
                }
                return true;
            }
        });
    }

    private void filterSuggestions(String query) {
        List<String> filtered = allProductsList.stream()
                .map(ProductGrid::getName)
                .filter(name -> name.toLowerCase().contains(query.toLowerCase()))
                .distinct()
                .limit(5)
                .collect(Collectors.toList());
        searchSuggestionAdapter.updateSuggestions(filtered);
    }
    
    private void performSearch(String query) {
        searchSuggestionsRecyclerView.setVisibility(View.GONE);
        List<ProductGrid> result = allProductsList.stream()
                .filter(p -> p.getName().toLowerCase().contains(query.toLowerCase()))
                .collect(Collectors.toList());
        productGridAdapter.setProducts(result);
        mainContentScroll.smoothScrollTo(0, productRecyclerView.getTop());
    }

    @Override
    public void onCategoryClick(Category category) {
        filterProductsByCategoryIdOrName(category.getId(), category.getName());
        Toast.makeText(this, "Đã chọn: " + category.getName(), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onProductClick(ProductGrid product) {
        Intent intent = new Intent(this, ProductDetailActivity.class);
        intent.putExtra("PRODUCT_NAME", product.getName());
        intent.putExtra("PRODUCT_PRICE", product.getPriceAsDouble());
        intent.putExtra("PRODUCT_IMAGE_URL", product.getImageUrl());
        intent.putExtra("PRODUCT_DESCRIPTION", product.getDescription());
        startActivity(intent);
    }
    
    @Override
    public void onFavoriteClick(ProductGrid product, int position) {
        Toast.makeText(this, "Đã thêm vào yêu thích: " + product.getName(), Toast.LENGTH_SHORT).show();
    }
    
    @Override
    public void onAddToCartClick(ProductGrid product, View view) {
        showAddToCartSnackBar(product.getName());
    }

    @Override
    public void onSuggestionClick(String suggestion) {
        searchView.setQuery(suggestion, true);
    }

    @Override
    public void onSliderClick(Slider slider) {
        Toast.makeText(this, "Bạn đã chọn: " + slider.getDescription(), Toast.LENGTH_SHORT).show();
    }
    
    private void getAIRecommendation() {
        Toast.makeText(this, "AI đang gợi ý món ngon cho bạn...", Toast.LENGTH_SHORT).show();
    }
    
    public void showAddToCartSnackBar(String productName) {
        if (mainContentScroll != null) {
            Snackbar.make(mainContentScroll, "Đã thêm " + productName + " vào giỏ hàng", Snackbar.LENGTH_SHORT)
                    .setAction("Xem", v -> startActivity(new Intent(this, CartActivity.class)))
                    .show();
        } else {
             Toast.makeText(this, "Đã thêm " + productName + " vào giỏ hàng", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void updateCartCount(int count) {
        if (tvCartCount != null) {
            if (count > 0) {
                tvCartCount.setVisibility(View.VISIBLE);
                tvCartCount.setText(String.valueOf(count));
            } else {
                tvCartCount.setVisibility(View.GONE);
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        sliderHandler.removeCallbacks(sliderRunnable);
    }

    @Override
    protected void onResume() {
        super.onResume();
        sliderHandler.postDelayed(sliderRunnable, 3000);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        detachListener(categoryRefActive, categoryListener);
        detachListener(productRefActive, productListener);
    }

    private void detachListener(DatabaseReference ref, ValueEventListener listener) {
        if (ref != null && listener != null) ref.removeEventListener(listener);
    }
}
