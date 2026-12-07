package fr.stocksecure;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

record LoginRequest(@Email @NotBlank String email,@NotBlank String password) {}
record LoginResponse(String token,String role,String email) {}
record ProductRequest(@NotBlank @Size(max=160) String name,@NotBlank @Size(max=80) String reference,@Min(0) int quantity,@Min(0) int alertThreshold,@DecimalMin("0.0") @Digits(integer=10,fraction=2) BigDecimal price,@Size(max=2048) @Pattern(regexp="^$|https://[^\\s]+") String imageUrl) {}
record MovementRequest(@NotNull Long productId,@NotNull MovementType type,@Min(1) int quantity) {}
record UserRequest(@Email @NotBlank String email,@Size(min=12,max=128) String password,Role role,Boolean enabled) {}
record UserView(Long id,String email,Role role,boolean enabled,java.time.Instant createdAt) {}
record ProductView(Long id,String name,String reference,int quantity,int alertThreshold,BigDecimal price,String imageUrl) {}
record MovementView(Long id,ProductView product,UserView user,MovementType type,int quantity,java.time.Instant createdAt) {}

@RestController @RequestMapping("/api") class Api {
 private final ProductRepository products; private final MovementRepository movements; private final UserRepository users; private final AuthService auth;
 Api(ProductRepository p,MovementRepository m,UserRepository u,AuthService a){products=p;movements=m;users=u;auth=a;}
 @PostMapping("/auth/login") LoginResponse login(@Valid @RequestBody LoginRequest r){return auth.login(r);}
 @GetMapping("/health") Map<String,String> health(){return Map.of("status","ok");}
 @GetMapping("/products") List<ProductView> products(){return products.findAll().stream().map(Api::view).toList();}
 @GetMapping("/products/{id}") ProductView product(@PathVariable Long id){return view(findProduct(id));}
 @PostMapping("/products") @PreAuthorize("hasRole('ADMIN')") ProductView create(@Valid @RequestBody ProductRequest r){Product p=new Product();map(p,r);return view(products.save(p));}
 @PutMapping("/products/{id}") @PreAuthorize("hasRole('ADMIN')") ProductView update(@PathVariable Long id,@Valid @RequestBody ProductRequest r){Product p=findProduct(id);map(p,r);return view(products.save(p));}
 @DeleteMapping("/products/{id}") @Transactional @PreAuthorize("hasRole('ADMIN')") ResponseEntity<Void> delete(@PathVariable Long id){Product p=findProduct(id);if(movements.existsByProduct_Id(id))throw new ResponseStatusException(HttpStatus.CONFLICT,"Suppression impossible : ce produit est lié à l’historique des mouvements de stock.");products.delete(p);return ResponseEntity.noContent().build();}
 @GetMapping("/movements") List<MovementView> movements(){return movements.findAllByOrderByCreatedAtDesc().stream().map(this::view).toList();}
 @PostMapping("/movements") @Transactional @PreAuthorize("hasAnyRole('ADMIN','EMPLOYE')") MovementView movement(@Valid @RequestBody MovementRequest r,Authentication authentication){
  Product p=products.findLockedById(r.productId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Produit introuvable"));
  if(r.type()==MovementType.SORTIE && r.quantity()>p.quantity)throw new ResponseStatusException(HttpStatus.CONFLICT,"Stock insuffisant");
  p.quantity += r.type()==MovementType.ENTREE ? r.quantity() : -r.quantity(); products.save(p);
  StockMovement m=new StockMovement();m.product=p;m.user=users.findByEmail(authentication.getName()).orElseThrow();m.type=r.type();m.quantity=r.quantity();return view(movements.save(m));
 }
 @GetMapping("/users") @PreAuthorize("hasRole('ADMIN')") List<UserView> users(){return users.findAll().stream().map(Api::view).toList();}
 @PostMapping("/users") @PreAuthorize("hasRole('ADMIN')") UserView createUser(@Valid @RequestBody UserRequest r){if(r.password()==null||r.password().length()<12)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Mot de passe de 12 caractères minimum requis");AppUser u=new AppUser();u.email=r.email().toLowerCase(Locale.ROOT);u.passwordHash=auth.hash(r.password());u.role=r.role()==null?Role.EMPLOYE:r.role();return view(users.save(u));}
 @PutMapping("/users/{id}") @PreAuthorize("hasRole('ADMIN')") UserView updateUser(@PathVariable Long id,@RequestBody UserRequest r){AppUser u=users.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Utilisateur introuvable"));if(r.role()!=null)u.role=r.role();if(r.enabled()!=null)u.enabled=r.enabled();if(r.password()!=null&&!r.password().isBlank()){if(r.password().length()<12)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Mot de passe trop court");u.passwordHash=auth.hash(r.password());}return view(users.save(u));}
 private Product findProduct(Long id){return products.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Produit introuvable"));}
 private MovementView view(StockMovement m){return new MovementView(m.id,view(m.product),view(m.user),m.type,m.quantity,m.createdAt);}
 private static ProductView view(Product p){return new ProductView(p.id,p.name,p.reference,p.quantity,p.alertThreshold,p.price,p.imageUrl);}
 private static UserView view(AppUser u){return new UserView(u.id,u.email,u.role,u.enabled,u.createdAt);}
 private void map(Product p,ProductRequest r){p.name=r.name();p.reference=r.reference();p.quantity=r.quantity();p.alertThreshold=r.alertThreshold();p.price=r.price();p.imageUrl=r.imageUrl()==null||r.imageUrl().isBlank()?null:r.imageUrl();}
}
