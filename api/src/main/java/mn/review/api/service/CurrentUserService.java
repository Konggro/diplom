package mn.review.api.service;

import mn.review.api.common.ApiException;
import mn.review.api.domain.Role;
import mn.review.api.domain.User;
import mn.review.api.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

/** JWT-ийн sub утгаар нэвтэрсэн хэрэглэгчийг өгөгдлийн сангаас уншиж, эрхийг шалгана. */
@Service
public class CurrentUserService {
    private final UserRepository users;

    public CurrentUserService(UserRepository users) {
        this.users = users;
    }

    public Optional<User> current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) return Optional.empty();
        try {
            return users.findById(UUID.fromString(jwt.getSubject()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /** Нэвтэрсэн, эрх нь хаагдаагүй хэрэглэгч. roles өгвөл тэдгээрийн аль нэг эрхтэй байх ёстой. */
    public User require(Role... roles) {
        User user = current().orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Эхлээд нэвтэрнэ үү."));
        if (user.isBlocked()) throw ApiException.forbidden("Таны эрх хязгаарлагдсан байна.");
        if (roles.length > 0 && Arrays.stream(roles).noneMatch(r -> r == user.getRole()))
            throw ApiException.forbidden("Энэ үйлдлийг хийх эрхгүй байна.");
        return user;
    }

    /** Эрх хаагдсан хэрэглэгч ч өөрийн мэдээллээ харах, бүртгэлээ устгах боломжтой. */
    public User requireSignedIn() {
        return current().orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Эхлээд нэвтэрнэ үү."));
    }
}
