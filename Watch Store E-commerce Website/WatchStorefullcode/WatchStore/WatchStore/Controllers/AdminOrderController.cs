using System;
using System.Collections.Generic;
using System.Linq;
using System.Web.Mvc;
using WatchStore.Models;

namespace WatchStore.Controllers
{
    public class AdminOrderController : Controller
    {
        private readonly WatchStoreDbContext db = new WatchStoreDbContext();

        private bool IsAdmin()
        {
            return Session["User_Role"] != null && (int)Session["User_Role"] == 0;
        }

        // ✅ Trang danh sách đơn hàng + tìm kiếm
        public ActionResult Index(string search)
        {
            var orders = db.Orders.AsQueryable();

            if (!string.IsNullOrEmpty(search))
            {
                search = search.Trim().ToLower();

                // Join với bảng User để tìm theo tên hoặc email
                orders = from o in db.Orders
                         join u in db.Users on o.CustemerId equals u.ID into ou
                         from u in ou.DefaultIfEmpty()
                         where (o.Code != null && o.Code.ToLower().Contains(search))
                            || (o.DeliveryName != null && o.DeliveryName.ToLower().Contains(search))
                            || (o.DeliveryPhone != null && o.DeliveryPhone.ToLower().Contains(search))
                            || (u.FullName != null && u.FullName.ToLower().Contains(search))
                            || (u.Email != null && u.Email.ToLower().Contains(search))
                         select o;
            }

            orders = orders.OrderByDescending(o => o.CreateDate);
            ViewBag.Search = search;
            return View(orders.ToList());
        }

        // ✅ Chi tiết đơn hàng — hiển thị thông tin người đặt + danh sách trạng thái
        public ActionResult Details(int id)
        {
            if (!IsAdmin()) return RedirectToAction("Index", "Home");

            var order = db.Orders.FirstOrDefault(o => o.Id == id);
            if (order == null) return HttpNotFound();

            var user = db.Users.FirstOrDefault(u => u.ID == order.CustemerId);
            ViewBag.User = user;
            ViewBag.Items = db.Orderdetails.Where(od => od.OrderId == id).ToList();
            ViewBag.Products = db.Products.ToList();

            var statusList = db.OrderStatuses.OrderBy(s => s.Id).ToList();
            ViewBag.StatusList = new SelectList(statusList, "Id", "Name", order.Status);

            var currentStatus = db.OrderStatuses.FirstOrDefault(s => s.Id == order.Status);
            ViewBag.CurrentStatusName = currentStatus != null ? currentStatus.Name : "Không xác định";

            return View(order);
        }

        // ✅ Cập nhật trạng thái đơn hàng
        [HttpPost]
        public ActionResult ChangeStatus(int id, int status)
        {
            if (!IsAdmin()) return RedirectToAction("Index", "Home");

            var order = db.Orders.Find(id);
            if (order == null) return HttpNotFound();

            order.Status = status;
            db.SaveChanges();

            TempData["message"] = "✅ Trạng thái đơn hàng đã được cập nhật.";
            TempData["alert"] = "success";
            return RedirectToAction("Details", new { id });
        }

        // ✅ Trang quản lý trạng thái đơn hàng (CÓ TRUYỀN orderId)
        public ActionResult ManageStatus(int? orderId)
        {
            if (!IsAdmin()) return RedirectToAction("Index", "Home");

            var list = db.OrderStatuses.OrderBy(s => s.Id).ToList();
            ViewBag.OrderId = orderId; // 🔸 Lưu orderId để quay lại trang chi tiết sau khi chỉnh sửa
            return View(list);
        }

        // ✅ Thêm trạng thái
        [HttpPost]
        public ActionResult AddStatus(string name, int? orderId)
        {
            if (!IsAdmin()) return RedirectToAction("Index", "Home");

            if (!string.IsNullOrEmpty(name))
            {
                var status = new OrderStatus { Name = name };
                db.OrderStatuses.Add(status);
                db.SaveChanges();
                TempData["message"] = "✅ Thêm trạng thái thành công!";
                TempData["alert"] = "success";
            }

            return RedirectToAction("ManageStatus", new { orderId });
        }

        // ✅ Sửa trạng thái
        [HttpPost]
        public ActionResult EditStatus(int id, string name, int? orderId)
        {
            if (!IsAdmin()) return RedirectToAction("Index", "Home");

            var status = db.OrderStatuses.Find(id);
            if (status != null && !string.IsNullOrEmpty(name))
            {
                status.Name = name;
                db.SaveChanges();
                TempData["message"] = "✏️ Cập nhật trạng thái thành công!";
                TempData["alert"] = "success";
            }

            return RedirectToAction("ManageStatus", new { orderId });
        }

        // ✅ Xóa trạng thái
        [HttpPost]
        public ActionResult DeleteStatus(int id, int? orderId)
        {
            if (!IsAdmin()) return RedirectToAction("Index", "Home");

            var status = db.OrderStatuses.Find(id);
            if (status != null)
            {
                bool isInUse = db.Orders.Any(o => o.Status == id);
                if (isInUse)
                {
                    TempData["message"] = "⚠️ Không thể xóa trạng thái đang được sử dụng trong đơn hàng!";
                    TempData["alert"] = "warning";
                }
                else
                {
                    db.OrderStatuses.Remove(status);
                    db.SaveChanges();
                    TempData["message"] = "🗑️ Đã xoá trạng thái!";
                    TempData["alert"] = "success";
                }
            }

            return RedirectToAction("ManageStatus", new { orderId });
        }

        // ✅ Nút Lưu tất cả trạng thái
        [HttpPost]
        [ValidateAntiForgeryToken]
        public ActionResult UpdateAllStatus(List<OrderStatus> statuses, int? orderId)
        {
            if (!IsAdmin()) return RedirectToAction("Index", "Home");

            if (statuses != null)
            {
                foreach (var s in statuses)
                {
                    var existing = db.OrderStatuses.Find(s.Id);
                    if (existing != null)
                    {
                        existing.Name = s.Name;
                    }
                }
                db.SaveChanges();
                TempData["message"] = "💾 Lưu thay đổi thành công!";
                TempData["alert"] = "success";
            }

            // ✅ Sau khi lưu sẽ quay lại trang ManageStatus, vẫn giữ orderId
            return RedirectToAction("ManageStatus", new { orderId });
        }

        // ✅ Xóa đơn hàng
        public ActionResult Delete(int id)
        {
            if (!IsAdmin()) return RedirectToAction("Index", "Home");

            var order = db.Orders.Find(id);
            if (order == null) return HttpNotFound();

            ViewBag.User = db.Users.FirstOrDefault(u => u.ID == order.CustemerId);
            return View(order);
        }

        [HttpPost, ActionName("Delete")]
        [ValidateAntiForgeryToken]
        public ActionResult DeleteConfirmed(int id)
        {
            if (!IsAdmin()) return RedirectToAction("Index", "Home");

            var order = db.Orders.Find(id);
            if (order == null) return HttpNotFound();

            var details = db.Orderdetails.Where(d => d.OrderId == id).ToList();
            db.Orderdetails.RemoveRange(details);
            db.Orders.Remove(order);
            db.SaveChanges();

            TempData["message"] = "🗑️ Đơn hàng đã xoá.";
            TempData["alert"] = "success";
            return RedirectToAction("Index");
        }
    }
}
