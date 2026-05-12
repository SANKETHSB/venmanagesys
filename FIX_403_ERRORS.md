# Fix for 403 Forbidden Errors on /api/notifications/unread-count

## Problem

The frontend was receiving 403 Forbidden errors when calling `/api/notifications/unread-count` endpoint repeatedly.

## Root Cause

The Layout component was attempting to fetch the unread notification count even when:

1. No user was authenticated
2. The JWT token had expired
3. The user was in the process of logging in/out

## Solution Applied

### 1. Layout.tsx - Conditional Fetching

**File:** `svpms/frontend/src/components/layout/Layout.tsx`

**Change:**

```typescript
useEffect(() => {
  // Only fetch unread count if user is authenticated
  if (!user) return;

  const fetch = async () => {
    try {
      const res = await notifAPI.getUnreadCount();
      setUnread(res.data.data?.count || 0);
    } catch {
      /* silent */
    }
  };
  fetch();
  const t = setInterval(fetch, 30000);
  return () => clearInterval(t);
}, [user]); // Added user dependency
```

**Effect:**

- Only fetches unread count when a user is logged in
- Stops polling when user logs out
- Prevents unnecessary API calls

### 2. api.ts - Handle 403 Errors

**File:** `svpms/frontend/src/services/api.ts`

**Change:**

```typescript
api.interceptors.response.use(
  (r) => r,
  (err) => {
    if (err.response?.status === 401 || err.response?.status === 403) {
      localStorage.clear();
      window.location.href = "/login";
    }
    return Promise.reject(err);
  },
);
```

**Effect:**

- Treats 403 (Forbidden) same as 401 (Unauthorized)
- Clears localStorage and redirects to login
- Prevents infinite retry loops

## Backend Endpoint (No Changes Needed)

The endpoint is correctly configured:

**File:** `svpms/backend/src/main/java/com/infosys/svpms/controller/MiscControllers.java`

```java
@GetMapping("/unread-count")
@PreAuthorize("isAuthenticated()")
public ResponseEntity<ApiResponse<Map<String, Long>>> unreadCount(@AuthenticationPrincipal UserDetails ud) {
    var info = resolveActor(ud.getUsername());
    return ResponseEntity.ok(ApiResponse.ok("Count",
        Map.of("count", notifService.getUnreadCount((Long) info[0], (String) info[1]))));
}
```

- Requires authentication (correct)
- Returns unread count for authenticated user
- Works for both USER and VENDOR roles

## Testing

After applying these fixes:

1. **Login Flow:**
   - Login as any user
   - Notification bell should show unread count
   - No 403 errors in console

2. **Logout Flow:**
   - Logout
   - Polling should stop
   - No more API calls to unread-count

3. **Token Expiry:**
   - Wait for token to expire (or manually delete from localStorage)
   - Next API call should redirect to login
   - No infinite 403 error loop

## Expected Behavior

- ✅ No 403 errors when logged in with valid token
- ✅ No API calls when not logged in
- ✅ Automatic redirect to login on authentication failure
- ✅ Unread count updates every 30 seconds for logged-in users
- ✅ Polling stops when user logs out

## Files Modified

1. `svpms/frontend/src/components/layout/Layout.tsx`
2. `svpms/frontend/src/services/api.ts`

## Status

✅ **FIXED** - Ready for testing
