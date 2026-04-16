using WatchStore.Models;
using WatchStore.Library;
using System;
using System.Linq;
using System.Web.Mvc;

namespace WatchStore.Controllers
{
    public class AccountController : Controller
    {
        private WatchStoreDbContext db = new WatchStoreDbContext();

        // ======= ĐĂNG NHẬP =======
        [HttpPost]
        [ValidateAntiForgeryToken]
        public JsonResult UserLogin(string User, string Password)
        {
            var username = (User ?? "").Trim().ToLower();
            var user = db.Users.FirstOrDefault(m =>
                m.Status == 1 &&
                (m.Phone == User ||
                 m.Email.ToLower() == username ||
                 m.Name == User));

            if (user == null)
                return Json(new { s = 1 }); // Không tồn tại

            Password = MyString.ToSHA256(Password);
            if (user.Password != Password)
                return Json(new { s = 2 }); // Sai mật khẩu

            Session["User_Name"] = user.FullName;
            Session["User_ID"] = user.ID;
            Session["User_Role"] = user.Access;

            return Json(new { s = 0 }); // Thành công
        }

        public ActionResult UserLogout()
        {
            Session.Clear();
            return Redirect("~/");
        }

        // ======= ĐĂNG KÝ =======
        [HttpPost]
        [ValidateAntiForgeryToken]
        public JsonResult Register(MUser user)
        {
            try
            {
                var fullName = (user.FullName ?? "").Trim();
                var name = (user.Name ?? "").Trim().ToLower();
                var email = (user.Email ?? "").Trim().ToLower();
                var phone = (user.Phone ?? "").Trim();
                var address = (user.Address ?? "").Trim();
                var password = (user.Password ?? "").Trim();

                if (string.IsNullOrEmpty(fullName) || string.IsNullOrEmpty(name) ||
                    string.IsNullOrEmpty(email) || string.IsNullOrEmpty(phone) ||
                    string.IsNullOrEmpty(password))
                {
                    return Json(new { Code = 1, Message = "Vui lòng nhập đầy đủ thông tin bắt buộc!" });
                }

                if (!IsStrongPassword(password))
                {
                    return Json(new
                    {
                        Code = 4,
                        Message = "Mật khẩu phải từ 6 ký tự, gồm chữ hoa, chữ thường, số và ký tự đặc biệt."
                    });
                }

                if (db.Users.Any(m => m.Name.ToLower() == name))
                {
                    return Json(new { Code = 2, Message = "Tên đăng nhập đã tồn tại." });
                }

                if (db.Users.Any(m => m.Email.ToLower() == email || m.Phone == phone))
                {
                    return Json(new { Code = 3, Message = "Email hoặc SĐT đã được sử dụng." });
                }

                user.FullName = fullName;
                user.Name = name;
                user.Email = email;
                user.Phone = phone;
                user.Address = address;
                user.Password = MyString.ToSHA256(password);
                user.Image = "";
                user.Status = 1;
                user.Access = 1;
                user.Created_at = DateTime.Now;
                user.Updated_at = DateTime.Now;
                user.Created_by = 1;
                user.Updated_by = 1;

                db.Configuration.ValidateOnSaveEnabled = false;
                db.Users.Add(user);
                db.SaveChanges();

                return Json(new { Code = 0, Message = "Đăng ký thành công!" });
            }
            catch (Exception ex)
            {
                return Json(new
                {
                    Code = -1,
                    Message = "Đăng ký thất bại.",
                    Error = ex.Message,
                    Inner = ex.InnerException?.Message
                });
            }
        }

        private bool IsStrongPassword(string password)
        {
            if (password.Length < 6) return false;
            if (!System.Text.RegularExpressions.Regex.IsMatch(password, @"[A-Z]")) return false;
            if (!System.Text.RegularExpressions.Regex.IsMatch(password, @"[a-z]")) return false;
            if (!System.Text.RegularExpressions.Regex.IsMatch(password, @"[0-9]")) return false;
            if (!System.Text.RegularExpressions.Regex.IsMatch(password, @"[\W_]")) return false;
            return true;
        }

        // ======= TRANG CÁ NHÂN =======
        public ActionResult Manage()
        {
            if (Session["User_Name"] == null) return Redirect("~/");

            int userId = Convert.ToInt32(Session["User_ID"]);
            var user = db.Users.FirstOrDefault(m => m.ID == userId);
            if (user == null) return RedirectToAction("NotFound");

            return View(user);
        }

        // ======= CHỈNH SỬA HỒ SƠ =======
        [HttpGet]
        public ActionResult EditProfile()
        {
            if (Session["User_Name"] == null) return Redirect("~/");

            int userId = Convert.ToInt32(Session["User_ID"]);
            var user = db.Users.FirstOrDefault(m => m.ID == userId);
            if (user == null) return RedirectToAction("NotFound");

            return View(user);
        }

        [HttpPost]
        [ValidateAntiForgeryToken]
        public ActionResult EditProfile(MUser model)
        {
            if (Session["User_Name"] == null) return Redirect("~/");

            int userId = Convert.ToInt32(Session["User_ID"]);
            var user = db.Users.FirstOrDefault(m => m.ID == userId);
            if (user == null) return RedirectToAction("NotFound");

            if (ModelState.IsValid)
            {
                user.FullName = model.FullName;
                user.Email = model.Email;
                user.Phone = model.Phone;
                user.Address = model.Address;
                user.Updated_at = DateTime.Now;
                db.SaveChanges();

                TempData["msg"] = "Cập nhật thành công!";
                return RedirectToAction("Manage");
            }

            return View(model);
        }

        // ======= ĐỔI MẬT KHẨU =======
        [HttpGet]
        public ActionResult ChangePassword()
        {
            if (Session["User_Name"] == null) return Redirect("~/");
            return View();
        }

        [HttpPost]
        [ValidateAntiForgeryToken]
        public ActionResult ChangePassword(string OldPassword, string NewPassword, string ConfirmPassword)
        {
            if (Session["User_Name"] == null) return Redirect("~/");

            if (string.IsNullOrEmpty(OldPassword) || string.IsNullOrEmpty(NewPassword) || string.IsNullOrEmpty(ConfirmPassword))
            {
                ModelState.AddModelError("", "Vui lòng nhập đầy đủ.");
                return View();
            }

            int userId = Convert.ToInt32(Session["User_ID"]);
            var user = db.Users.FirstOrDefault(m => m.ID == userId);
            if (user == null) return RedirectToAction("NotFound");

            if (MyString.ToSHA256(OldPassword) != user.Password)
            {
                ModelState.AddModelError("", "Mật khẩu cũ không đúng.");
                return View();
            }

            if (NewPassword != ConfirmPassword)
            {
                ModelState.AddModelError("", "Mật khẩu mới không khớp.");
                return View();
            }

            if (!IsStrongPassword(NewPassword))
            {
                ModelState.AddModelError("", "Mật khẩu mới không đủ mạnh.");
                return View();
            }

            user.Password = MyString.ToSHA256(NewPassword);
            db.SaveChanges();

            TempData["msg"] = "Đổi mật khẩu thành công!";
            return RedirectToAction("Manage");
        }

        // ======= ĐƠN HÀNG =======
        public ActionResult Order()
        {
            if (Session["User_Name"] == null) return Redirect("~/");

            int userId = Convert.ToInt32(Session["User_ID"]);
            var orders = db.Orders.Where(m => m.CustemerId == userId)
                .OrderByDescending(m => m.CreateDate)
                .ToList();

            ViewBag.itemOrder = db.Orderdetails.ToList();
            ViewBag.productOrder = db.Products.ToList();
            ViewBag.Info = db.Users.FirstOrDefault(m => m.ID == userId);

            return View(orders);
        }

        public ActionResult OrderDetails(int id)
        {
            if (Session["User_Name"] == null) return Redirect("~/");

            int userId = Convert.ToInt32(Session["User_ID"]);
            var order = db.Orders.FirstOrDefault(m => m.CustemerId == userId && m.Id == id);
            if (order == null) return RedirectToAction("NotFound");

            ViewBag.Order = order;
            ViewBag.productOrder = db.Products.ToList();
            var items = db.Orderdetails.Where(m => m.OrderId == order.Id).ToList();

            return View(items);
        }

        public ActionResult NotFound()
        {
            return View();
        }

        // ======= QUÊN MẬT KHẨU (ĐỔI TRỰC TIẾP) =======
        [HttpGet]
        public ActionResult ForgotPassword()
        {
            return View();
        }

        [HttpPost]
        [ValidateAntiForgeryToken]
        [ActionName("ForgotPassword")]
        public ActionResult ForgotPassword_Post(string Email, string NewPassword, string ConfirmPassword)
        {
            if (string.IsNullOrEmpty(Email) || string.IsNullOrEmpty(NewPassword) || string.IsNullOrEmpty(ConfirmPassword))
            {
                ViewBag.Error = "Vui lòng nhập đầy đủ.";
                return View();
            }

            if (NewPassword != ConfirmPassword)
            {
                ViewBag.Error = "Mật khẩu mới không khớp.";
                return View();
            }

            var user = db.Users.FirstOrDefault(x => x.Email == Email.Trim());
            if (user == null)
            {
                ViewBag.Error = "Email không tồn tại.";
                return View();
            }

            user.Password = MyString.ToSHA256(NewPassword);
            db.SaveChanges();

            ViewBag.Message = "Đổi mật khẩu thành công. Vui lòng đăng nhập!";
            return View();
        }

        public ActionResult Login()
        {
            return Redirect("~/");
        }
    }
}
