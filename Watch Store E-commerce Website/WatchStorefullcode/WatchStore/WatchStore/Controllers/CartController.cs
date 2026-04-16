using WatchStore.Library;
using WatchStore.Models;
using System;
using System.Collections.Generic;
using System.Linq;
using System.Web;
using System.Web.Mvc;

namespace WatchStore.Controllers
{
    public class CartController : Controller
    {
        private WatchStoreDbContext db = new WatchStoreDbContext();

        public ActionResult Index() => View();

        [HttpPost]
        [ValidateAntiForgeryToken]
        public ActionResult Add(int pid, int qty)
        {
            if (Session["User_ID"] == null)
                return Json(new { result = 4 });

            var p = db.Products.FirstOrDefault(m => m.Status == 1 && m.ID == pid);
            if (p == null || p.Quantity < qty)
                return Json(new { result = 3 });

            var cart = Session["Cart"] as List<ModelCart> ?? new List<ModelCart>();
            var existing = cart.FirstOrDefault(m => m.ProductID == pid);

            if (existing != null)
            {
                existing.Quantity += qty;
                Session["Cart"] = cart;
                return Json(new { result = 2 });
            }

            cart.Add(new ModelCart
            {
                ProductID = p.ID,
                Name = p.Name,
                Slug = p.Slug,
                Image = p.Image,
                Quantity = qty,
                Price = p.Discount == 1 ? p.ProPrice : p.Price
            });

            Session["Cart"] = cart;
            return Json(new { result = 1 });
        }

        public ActionResult Set(int pid, int qty)
        {
            var p = db.Products.FirstOrDefault(m => m.Status == 1 && m.ID == pid);
            if (p == null || p.Quantity < qty)
                return Json(new { result = 2 });

            var cart = Session["Cart"] as List<ModelCart>;
            if (cart != null)
            {
                var item = cart.FirstOrDefault(m => m.ProductID == pid);
                if (item != null)
                {
                    item.Quantity = qty;
                    Session["Cart"] = cart;
                    return Json(new { result = 1 });
                }
            }

            return Json(new { result = 0 });
        }

        public JsonResult Update(int pid, string option)
        {
            var sCart = Session["Cart"] as List<ModelCart>;
            if (sCart == null) return Json(null);

            var c = sCart.FirstOrDefault(m => m.ProductID == pid);
            if (c != null)
            {
                switch (option)
                {
                    case "add": c.Quantity++; break;
                    case "minus": c.Quantity = Math.Max(1, c.Quantity - 1); break;
                    case "remove":
                        sCart.Remove(c);
                        if (!sCart.Any())
                            Session.Remove("Cart");
                        break;
                }

                Session["Cart"] = sCart;
                return Json(1);
            }

            return Json(null);
        }

        public ActionResult RemoveAll()
        {
            Session.Remove("Cart");
            Notification.set_flash("Đã xóa toàn bộ sản phẩm trong giỏ hàng!", "success");
            return Redirect("~/gio-hang");
        }

        public ActionResult Checkout()
        {
            if (Session["User_Name"] == null || Session["Cart"] == null)
                return RedirectToAction("Index", "Cart");

            int user_id = Convert.ToInt32(Session["User_ID"]);
            ViewBag.Info = db.Users.FirstOrDefault(m => m.ID == user_id);
            return View();
        }

        [HttpPost]
        [ValidateAntiForgeryToken]
        public ActionResult Payment(string Email, string Address, string FullName, string Phone, string PaymentMethod)
        {
            if (Session["User_ID"] == null || Session["Cart"] == null)
                return Json(new { success = false, message = "Vui lòng đăng nhập và có giỏ hàng." });

            try
            {
                int user_id = Convert.ToInt32(Session["User_ID"]);
                var cart = (List<ModelCart>)Session["Cart"];
                decimal total = cart.Sum(c => (decimal)c.Price * c.Quantity);
                string token = Guid.NewGuid().ToString();

                var order = new MOrder
                {
                    Code = DateTime.Now.ToString("yyyyMMddHHmmss"),
                    CustemerId = user_id,
                    CreateDate = DateTime.Now,
                    DeliveryAddress = Address,
                    DeliveryEmail = Email,
                    DeliveryPhone = Phone,
                    DeliveryName = FullName,

                    // ✅ Thanh toán COD hay QR đều tính doanh thu ngay
                    Status = 1,

                    TotalAmount = total,
                    DeliveryPaymentMethod = PaymentMethod,

                    // ✅ COD = chưa thanh toán, QR = đã thanh toán
                    StatusPayment = PaymentMethod == "COD" ? 0 : 1,

                    ConfirmToken = token
                };



                db.Orders.Add(order);
                db.SaveChanges();

                // ✅ Lưu chi tiết đơn hàng
                foreach (var c in cart)
                {
                    db.Orderdetails.Add(new MOrderdetail
                    {
                        OrderId = order.Id,
                        ProductId = c.ProductID,
                        Price = c.Price,
                        Quantity = c.Quantity,
                        Amount = c.Price * c.Quantity
                    });
                }

                db.SaveChanges();

                // ✅ TRỪ TỒN KHO SAU KHI LƯU ĐƠN HÀNG THÀNH CÔNG
                foreach (var c in cart)
                {
                    var product = db.Products.FirstOrDefault(p => p.ID == c.ProductID);
                    if (product != null)
                    {
                        if (product.Quantity >= c.Quantity)
                            product.Quantity -= c.Quantity;
                        else
                            product.Quantity = 0;
                    }
                }
                db.SaveChanges();

                // ✅ Xóa giỏ hàng sau khi đặt
                Session.Remove("Cart");

                // ✅ Gửi mail xác nhận
                SendOrderConfirmEmail(Email, FullName, token, cart, total);

                if (PaymentMethod != "COD")
                {
                    var qrUrl = GenerateQRCode(total, $"Thanh toan don hang #{order.Id}");

                    var vm = new OrderViewModel
                    {
                        OrderId = order.Id,
                        Total = total,
                        QRCodeUrl = qrUrl
                    };

                    return View("PaymentQRCode", vm);
                }
                else
                {
                    return Json(new { success = true, message = "Đặt hàng thành công! Vui lòng kiểm tra email để xác nhận đơn hàng." });
                }
            }
            catch (Exception ex)
            {
                var error = ex.InnerException != null ? ex.InnerException.Message : ex.Message;
                return Json(new { success = false, message = "Lỗi hệ thống: " + error });
            }
        }

        public ActionResult ConfirmOrder(string token)
        {
            var order = db.Orders.FirstOrDefault(m => m.ConfirmToken == token && m.Status == 0);
            if (order == null)
                return Redirect("~/");

            order.Status = 1;
            db.SaveChanges();

            TempData["OrderSuccess"] = order.Code;
            return RedirectToAction("CheckoutSuccess");
        }

        public ActionResult CheckoutSuccess()
        {
            ViewBag.OrderCode = TempData["OrderSuccess"];
            return View();
        }

        public JsonResult CheckAuth() => Json(Session["User_Name"] != null ? 1 : 0, JsonRequestBehavior.AllowGet);

        private void SendOrderConfirmEmail(string toEmail, string customerName, string token, List<ModelCart> cart, decimal total)
        {
            string confirmUrl = Url.Action("ConfirmOrder", "Cart", new { token }, Request.Url.Scheme);

            string body = $"<h2>Xin chào {customerName},</h2>";
            body += "<p>Cảm ơn bạn đã đặt hàng tại <b>WatchStore</b>.</p>";
            body += "<p>Vui lòng nhấn vào nút dưới đây để xác nhận đơn hàng của bạn:</p>";
            body += $"<p style='margin:20px 0;'><a href='{confirmUrl}' style='background-color:#28a745;color:white;padding:10px 20px;text-decoration:none;border-radius:5px;'>Xác nhận đơn hàng</a></p>";

            body += "<h3>Chi tiết đơn hàng:</h3>";
            body += "<table border='1' cellpadding='5' cellspacing='0' style='border-collapse: collapse;'><tr style='background-color:#f2f2f2;'><th>Sản phẩm</th><th>Số lượng</th><th>Đơn giá</th><th>Thành tiền</th></tr>";

            foreach (var item in cart)
            {
                body += $"<tr><td>{item.Name}</td><td>{item.Quantity}</td><td>{item.Price:N0}₫</td><td>{(item.Quantity * item.Price):N0}₫</td></tr>";
            }

            body += $"</table><p><strong>Tổng cộng: {total:N0}₫</strong></p><br />";
            body += "<p>Trân trọng,</p><p><b>WatchStore Team</b></p>";

            MailHelper.SendMail(toEmail, "Xác nhận đơn hàng - WatchStore", body);
        }

        private string GenerateQRCode(decimal amount, string note)
        {
            var stk = "0357144126";
            var name = "NGUYEN QUANG HUNG";
            var encodedNote = HttpUtility.UrlEncode(note);
            return $"https://img.vietqr.io/image/MB-{stk}-compact2.png?amount={amount}&addInfo={encodedNote}&accountName={name}";
        }

        // ⭐ Chức năng lịch sử mua hàng
        public ActionResult History()
        {
            if (Session["User_ID"] == null)
                return RedirectToAction("Login", "User");

            int userId = Convert.ToInt32(Session["User_ID"]);
            var orders = db.Orders
                .Where(o => o.CustemerId == userId)
                .OrderByDescending(o => o.CreateDate)
                .ToList();

            return View(orders);
        }

        public ActionResult OrderDetail(int id)
        {
            if (Session["User_ID"] == null)
                return RedirectToAction("Login", "User");

            var order = db.Orders.Include("User").FirstOrDefault(o => o.Id == id);
            if (order == null || order.CustemerId != (int)Session["User_ID"])
                return Redirect("~/");

            var details = db.Orderdetails.Where(d => d.OrderId == id).ToList();
            ViewBag.Order = order;
            return View(details);
        }
    }
    }
