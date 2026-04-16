using System;
using System.Collections.Generic;
using System.Linq;
using System.Web.Mvc;
using WatchStore.Models;
using System.Data.Entity;
using WatchStore.ViewModels;

namespace WatchStore.Controllers
{
    public class ThongKeController : Controller
    {
        private WatchStoreDbContext db = new WatchStoreDbContext();

        private bool IsAdmin()
        {
            // ✅ nếu web bạn lưu role khác thì chỉ cần sửa ở đây
            return Session["User_Role"] != null && (int)Session["User_Role"] == 0;
        }

        // ======================== THEO NGÀY ========================
        public ActionResult DoanhThuTheoNgay()
        {
            if (!IsAdmin()) return RedirectToAction("Login", "Account");

            var data = db.Orders
                .Where(x => x.Status == 1)
                .GroupBy(x => DbFunctions.TruncateTime(x.CreateDate))
                .Select(g => new ThongKeDoanhSoViewModel
                {
                    Ngay = g.Key.Value,
                    TongDoanhThu = g.Sum(x => x.TotalAmount) ?? 0,
                    SoLuongDonHang = g.Count()
                })
                .OrderBy(x => x.Ngay)
                .ToList();

            ViewBag.Type = "day";
            return View("ThongKeChart", data); // ✅ Trả về 1 view duy nhất
        }

        // ======================== THEO THÁNG ========================
        public ActionResult DoanhThuTheoThang()
        {
            if (!IsAdmin()) return RedirectToAction("Login", "Account");

            var rawData = db.Orders
                .Where(x => x.Status == 1)
                .GroupBy(x => new
                {
                    x.CreateDate.Year,
                    x.CreateDate.Month
                })
                .Select(g => new
                {
                    Year = g.Key.Year,
                    Month = g.Key.Month,
                    TongDoanhThu = g.Sum(x => x.TotalAmount) ?? 0,
                    SoLuongDonHang = g.Count()
                })
                .ToList(); // ✅ EF chỉ xử lý tới đây, chưa tạo DateTime

            var data = rawData.Select(g => new ThongKeDoanhSoViewModel
            {
                Ngay = new DateTime(g.Year, g.Month, 1),
                TongDoanhThu = g.TongDoanhThu,
                SoLuongDonHang = g.SoLuongDonHang
            })
            .OrderBy(x => x.Ngay)
            .ToList();

            ViewBag.Type = "month";
            return View("ThongKeChart", data);
        }

        // ======================== THEO NĂM ========================
        public ActionResult DoanhThuTheoNam()
        {
            if (!IsAdmin()) return RedirectToAction("Login", "Account");

            // Bước 1: Lấy dữ liệu thô từ DB (chỉ các phép toán mà EF hiểu)
            var rawData = db.Orders
                .Where(x => x.Status == 1)
                .GroupBy(x => x.CreateDate.Year)
                .Select(g => new
                {
                    Year = g.Key,
                    TongDoanhThu = g.Sum(x => x.TotalAmount) ?? 0,
                    SoLuongDonHang = g.Count()
                })
                .ToList(); // ✅ EF chỉ xử lý đến đây

            // Bước 2: Tạo đối tượng ViewModel có DateTime thật
            var data = rawData.Select(g => new ThongKeDoanhSoViewModel
            {
                Ngay = new DateTime(g.Year, 1, 1),
                TongDoanhThu = g.TongDoanhThu,
                SoLuongDonHang = g.SoLuongDonHang
            })
            .OrderBy(x => x.Ngay)
            .ToList();

            ViewBag.Type = "year";
            return View("ThongKeChart", data);
        }

    }
}
