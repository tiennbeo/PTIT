/** Một dòng dữ liệu JSON bất kỳ trả về từ API. */
export type Row = Record<string, any>;

/** Người dùng đang đăng nhập (GET /auth/me). */
export interface User {
  id: number;
  username: string;
  full_name: string;
  email: string;
  role: string;
  department_id: number | null;
  team_id: number | null;
  permissions: string[];
}
