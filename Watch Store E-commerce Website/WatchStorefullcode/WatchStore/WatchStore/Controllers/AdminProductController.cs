using System;
using System.IO;
using System.Linq;
using System.Web;
using System.Web.Mvc;
using WatchStore.Models;

namespace WatchStore.Controllers
{
    public class AdminProductController : Controller
    {
        private WatchStoreDbContext db = new WatchStoreDbContext();

        // 📋 Danh sách sản phẩm
        public ActionResult Index()
        {
            var products = db.Products.ToList();
            return View(products);
        }

        // ➕ Tạo mới sản phẩm
        public ActionResult Create()
        {
            return View();
        }

        [HttpPost]
        [ValidateAntiForgeryToken]
        public ActionResult Create(MProduct product, HttpPostedFileBase ImageFile)
        {
            if (ModelState.IsValid)
            {
                if (ImageFile != null && ImageFile.ContentLength > 0)
                {
                    string fileName = Path.GetFileName(ImageFile.FileName);
                    string path = Path.Combine(Server.MapPath("~/Public/user/img/product"), fileName);
                    ImageFile.SaveAs(path);
                    product.Image = fileName;
                }

                product.Created_at = DateTime.Now;
                db.Products.Add(product);
                db.SaveChanges();
                return RedirectToAction("Index");
            }

            return View(product);
        }

        // ✏️ Chỉnh sửa sản phẩm
        public ActionResult Edit(int id)
        {
            var product = db.Products.Find(id);
            if (product == null) return HttpNotFound();
            return View(product);
        }

        [HttpPost]
        [ValidateAntiForgeryToken]
        public ActionResult Edit(MProduct product, HttpPostedFileBase ImageFile)
        {
            if (ModelState.IsValid)
            {
                var oldProduct = db.Products.Find(product.ID);
                if (oldProduct == null) return HttpNotFound();

                oldProduct.Name = product.Name;
                oldProduct.Price = product.Price;
                oldProduct.Quantity = product.Quantity;
                oldProduct.Detail = product.Detail;
                oldProduct.Description = product.Description;
                oldProduct.MetaKey = product.MetaKey;
                oldProduct.MetaDesc = product.MetaDesc;
                oldProduct.ProPrice = product.ProPrice;
                oldProduct.Discount = product.Discount;
                oldProduct.CateID = product.CateID;
                oldProduct.Updated_at = DateTime.Now;

                if (ImageFile != null && ImageFile.ContentLength > 0)
                {
                    string fileName = Path.GetFileName(ImageFile.FileName);
                    string path = Path.Combine(Server.MapPath("~/Public/user/img/product"), fileName);
                    ImageFile.SaveAs(path);
                    oldProduct.Image = fileName;
                }

                db.SaveChanges();
                return RedirectToAction("Index");
            }

            return View(product);
        }

        // ❌ Xóa sản phẩm
        public ActionResult Delete(int id)
        {
            var product = db.Products.Find(id);
            if (product == null) return HttpNotFound();

            db.Products.Remove(product);
            db.SaveChanges();
            return RedirectToAction("Index");
        }

        // 📦 Nhập thêm hàng hoặc cập nhật tồn kho
        public ActionResult ImportStock(int id)
        {
            var product = db.Products.Find(id);
            if (product == null) return HttpNotFound();
            return View(product);
        }

        [HttpPost]
        [ValidateAntiForgeryToken]
        public ActionResult ImportStock(int id, int? quantity, int? newQuantity, string updateType)
        {
            var product = db.Products.Find(id);
            if (product == null) return HttpNotFound();

            if (updateType == "add")
            {
                if (quantity == null || quantity <= 0)
                {
                    ModelState.AddModelError("", "Số lượng nhập phải lớn hơn 0");
                    return View(product);
                }
                product.Quantity += quantity.Value;
                TempData["Success"] = $"✅ Đã nhập thêm {quantity} sản phẩm cho '{product.Name}'.";
            }
            else if (updateType == "set")
            {
                if (newQuantity == null || newQuantity < 0)
                {
                    ModelState.AddModelError("", "Số lượng tồn kho không hợp lệ");
                    return View(product);
                }
                product.Quantity = newQuantity.Value;
                TempData["Success"] = $"📝 Đã cập nhật tồn kho của '{product.Name}' thành {newQuantity}.";
            }

            product.Updated_at = DateTime.Now;
            db.SaveChanges();

            return RedirectToAction("Index", "AdminProduct");
        }
    }
}
