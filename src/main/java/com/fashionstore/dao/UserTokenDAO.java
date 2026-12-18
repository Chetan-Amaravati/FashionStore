package com.fashionstore.dao;

import com.fashionstore.model.UserToken;

import java.sql.Timestamp;
import java.util.Optional;

public interface UserTokenDAO {

    void createToken(int userId, String tokenHash, String tokenType, Timestamp expiresAt);

    Optional<UserToken> findValidToken(String tokenHash, String tokenType);

    boolean markUsed(long tokenId);

    void invalidateAllForUserAndType(int userId, String tokenType);
}
