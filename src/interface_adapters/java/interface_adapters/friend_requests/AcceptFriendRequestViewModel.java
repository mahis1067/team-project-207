package interface_adapters.friend_requests;

/** View model state for accepting a friend request. */
public class AcceptFriendRequestViewModel {
  private String status;
  private String errorMessage;

  /** Creates an empty view model. */
  public AcceptFriendRequestViewModel() {
  }

  /** @return the friendship status */
  public String getStatus() {
    return status;
  }

  /** @param status the friendship status */
  public void setStatus(String status) {
    this.status = status;
  }

  /** @return the error message, or null on success */
  public String getErrorMessage() {
    return errorMessage;
  }

  /** @param errorMessage the failure message */
  public void setErrorMessage(String errorMessage) {
    this.errorMessage = errorMessage;
  }
}
