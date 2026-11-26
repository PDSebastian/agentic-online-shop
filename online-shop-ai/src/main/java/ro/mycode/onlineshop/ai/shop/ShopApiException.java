package ro.mycode.onlineshop.ai.shop;

import lombok.Getter;

@Getter
public class ShopApiException extends RuntimeException {

    private final int status;

    public ShopApiException(int status, String detail) {
        super(detail);
        this.status = status;
    }
}
