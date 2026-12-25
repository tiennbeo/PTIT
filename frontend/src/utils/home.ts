/** Trang mặc định sau đăng nhập, theo quyền của người dùng. */
export function homePath(can: (p: string) => boolean) {
  return can("REPORT_VIEW")
    ? "/dashboard"
    : can("PROJECT_VIEW")
      ? "/projects"
      : can("USER_MANAGE")
        ? "/users"
        : "/profile";
}
