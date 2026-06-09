package com.barfstore.common.formatter;

public final class ResourceMessages {

  private ResourceMessages() {}

  public static final class InventoryNotFound {
    public static final String INVENTORY_NOT_FOUND = "Inventory not found for product {}";

    private InventoryNotFound() {}
  }

  public static final class DeviceNotFound {
    public static final String DEVICE_NOT_FOUND = "Device {} was not found";

    private DeviceNotFound() {}
  }

  public static final class CustomerNotFound {
    public static final String CUSTOMER_NOT_FOUND = "Customer {} was not found";

    private CustomerNotFound() {}
  }

  public static final class AddressNotFound {
    public static final String ADDRESS_NOT_FOUND = "Address {} was not found";

    private AddressNotFound() {}
  }

  public static final class InvalidField {
    public static final String INVALID_FIELD = "Invalid value {} for field {}";

    private InvalidField() {}
  }

  public static final class UnauthorizedInvalidCredentials {
    public static final String UNAUTHORIZED_INVALID_CREDENTIALS = "Invalid credentials: {}";

    private UnauthorizedInvalidCredentials() {}
  }

  public static final class UnauthorizedAccountInactive {
    public static final String UNAUTHORIZED_ACCOUNT_INACTIVE = "Account is inactive for: {}";

    private UnauthorizedAccountInactive() {}
  }

  public static final class UnauthorizedInvalidOrExpiredToken {
    public static final String UNAUTHORIZED_INVALID_OR_EXPIRED_TOKEN = "Invalid or expired token";

    private UnauthorizedInvalidOrExpiredToken() {}
  }

  public static final class UnauthorizedIncorrectPassword {
    public static final String UNAUTHORIZED_INCORRECT_PASSWORD = "Password is incorrect";

    private UnauthorizedIncorrectPassword() {}
  }

}
