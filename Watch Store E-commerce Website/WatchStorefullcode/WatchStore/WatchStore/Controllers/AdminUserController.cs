using System;
using System.Linq;
using System.Web.Mvc;
using WatchStore.Models;

namespace WatchStore.Controllers
{
    public class AdminUserController : Controller
    {
        private WatchStoreDbContext db = new WatchStoreDbContext();

        // ✅ Chỉ Admin được quyền
        public ActionResult Index(string keyword = "")
        {
            if (!IsAdmin()) return RedirectToAction("Index", "Home");

            var users = db.Users.AsQueryable();

            if (!string.IsNullOrEmpty(keyword))
            {
                users = users.Where(u =>
                    u.FullName.Contains(keyword) ||
                    u.Email.Contains(keyword) ||
                    u.Phone.Contains(keyword));
            }

            return View(users.OrderByDescending(u => u.ID).ToList());
        }

        public ActionResult Edit(int id)
        {
            if (!IsAdmin()) return RedirectToAction("Index", "Home");

            var user = db.Users.Find(id);
            if (user == null)
                return HttpNotFound();

            return View(user);
        }

        [HttpPost]
        [ValidateAntiForgeryToken]
        public ActionResult Edit(MUser user)
        {
            if (!IsAdmin())
                return RedirectToAction("Index", "Home");

            // Bỏ validate Name, Password nếu không cần nhập
            ModelState["Name"].Errors.Clear();
            ModelState["Password"].Errors.Clear();

            if (ModelState.IsValid)
            {
                var old = db.Users.Find(user.ID);
                if (old == null) return HttpNotFound();

                old.FullName = user.FullName;
                old.Email = user.Email;
                old.Phone = user.Phone;
                old.Access = user.Access;
                old.Status = user.Status;
                old.Updated_at = DateTime.Now;
                old.Updated_by = Convert.ToInt32(Session["User_ID"]);

                db.SaveChanges();

                TempData["message"] = "Cập nhật tài khoản thành công!";
                TempData["alert"] = "success";

                return RedirectToAction("Index");
            }
            else
            {
                var errorList = ModelState.Values
                    .SelectMany(v => v.Errors)
                    .Select(e => e.ErrorMessage)
                    .ToList();

                TempData["message"] = "Lỗi khi lưu: " + string.Join(", ", errorList);
                TempData["alert"] = "error";

                return View(user);
            }
        }


        public ActionResult Delete(int id)
        {
            if (!IsAdmin()) return RedirectToAction("Index", "Home");

            var user = db.Users.Find(id);
            if (user == null)
                return HttpNotFound();

            db.Users.Remove(user);
            db.SaveChanges();

            TempData["message"] = "Đã xoá tài khoản.";
            TempData["alert"] = "success";
            return RedirectToAction("Index");
        }

        // ✅ Khoá hoặc mở tài khoản
        public ActionResult ToggleStatus(int id)
        {
            if (!IsAdmin()) return RedirectToAction("Index", "Home");

            var user = db.Users.Find(id);
            if (user == null) return HttpNotFound();

            user.Status = (user.Status == 1) ? 0 : 1;
            user.Updated_at = DateTime.Now;
            user.Updated_by = (int)Session["User_ID"]; // ✅ hoặc gán mặc định là 1

            db.SaveChanges();

            TempData["message"] = "Thay đổi trạng thái thành công.";
            TempData["alert"] = "success";

            return RedirectToAction("Index");
        }

        // ✅ Reset mật khẩu về mặc định
        public ActionResult ResetPassword(int id)
        {
            if (!IsAdmin()) return RedirectToAction("Index", "Home");

            var user = db.Users.Find(id);
            if (user == null) return HttpNotFound();

            user.Password = MyString.ToSHA256("123456");
            user.Updated_at = DateTime.Now;
            user.Updated_by = (int)Session["User_ID"]; // ✅ hoặc 1

            db.SaveChanges();

            TempData["message"] = "Mật khẩu đã được đặt lại về mặc định (123456).";
            TempData["alert"] = "success";

            return RedirectToAction("Index");
        }

        // ✅ Check quyền Admin
        private bool IsAdmin()
        {
            return Session["User_Role"] != null && (int)Session["User_Role"] == 0;
        }
    }
}
