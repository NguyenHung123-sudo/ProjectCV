using WatchStore.Models;
using System;
using System.Collections.Generic;
using System.Linq;
using System.Web;
using System.Web.Mvc;

namespace WatchStore.Controllers
{
    [Authorize]
    public class ModuleController : Controller
    {
        private WatchStoreDbContext db = new WatchStoreDbContext();

        public ActionResult Index()
        {
            return View();
        }

        [AllowAnonymous]
        public ActionResult Header()
        {
            return PartialView("_Header");
        }

        [AllowAnonymous]
        public ActionResult CategorySearch()
        {
            var list = db.Categorys.Where(m => m.Status == 1 && m.ParentId == 0);
            return PartialView("_CategorySearch", list);
        }

        [AllowAnonymous]
        public ActionResult Cart()
        {
            return PartialView("_Cart");
        }

        [AllowAnonymous]
        public ActionResult Navbar()
        {
            return PartialView("_Navbar");
        }

        [AllowAnonymous]
        public ActionResult ProductView()
        {
            return PartialView("_ProductView");
        }

        [AllowAnonymous]
        public ActionResult LatestNew()
        {
            var list = db.Posts.Where(m => m.Status == 1 && m.Type == "post")
                               .OrderByDescending(m => m.Created_At)
                               .Take(3)
                               .ToList();
            return PartialView("_LatestNew", list);
        }

        [AllowAnonymous]
        public ActionResult LatestNewListing()
        {
            var list = db.Posts.Where(m => m.Status == 1 && m.Type == "post")
                               .OrderByDescending(m => m.Created_At)
                               .Take(8)
                               .ToList();
            return PartialView("_LatestNewListing", list);
        }

        [AllowAnonymous]
        public ActionResult Brand()
        {
            return PartialView("_Brand");
        }

        [AllowAnonymous]
        public ActionResult CompanyFacality()
        {
            return PartialView("_CompanyFacality");
        }

        [AllowAnonymous]
        public ActionResult Footer()
        {
            return PartialView("_Footer");
        }

        [AllowAnonymous]
        public ActionResult Copyright()
        {
            return PartialView("_Copyright");
        }

        [AllowAnonymous]
        public ActionResult LinkHeader()
        {
            return PartialView("_LinkHeader");
        }

        [AllowAnonymous]
        public ActionResult LinkFooter()
        {
            return PartialView("_LinkFooter");
        }

        [AllowAnonymous]
        public ActionResult Category()
        {
            var list = db.Categorys.Where(m => m.Status == 1 && m.ParentId == 0);
            return PartialView("_Category", list);
        }

        [AllowAnonymous]
        public ActionResult CategoryChild(int id)
        {
            var list = db.Categorys.Where(m => m.Status == 1 && m.ParentId == id);
            return PartialView("_CategoryChild", list);
        }

        [AllowAnonymous]
        public ActionResult CategoryFooter()
        {
            var list = db.Categorys.Where(m => m.Status == 1 && m.ParentId == 0);
            return PartialView("_CategoryFooter", list);
        }

        [AllowAnonymous]
        public ActionResult ProductNew()
        {
            var list = db.Products.Where(m => m.Status == 1 && m.Discount != 0)
                                  .Take(8)
                                  .ToList();
            return PartialView("_ProductNew", list);
        }

        [AllowAnonymous]
        public ActionResult Sale()
        {
            var list = db.Products.Where(m => m.Status == 1)
                                  .OrderByDescending(m => m.Created_at)
                                  .Take(8)
                                  .ToList();
            return PartialView("_Sale", list);
        }

        [AllowAnonymous]
        public ActionResult Sell()
        {
            var list = (from p in db.Products
                        let totalQuantity = (from op in db.Orderdetails
                                             join o in db.Orders on op.OrderId equals o.Id
                                             where op.ProductId == p.ID
                                             select op.Quantity).Sum()
                        where totalQuantity > 0
                        orderby totalQuantity descending
                        select p).Take(8);
            return PartialView("_Sell", list);
        }

        [AllowAnonymous]
        public ActionResult Feature()
        {
            return PartialView("_Feature");
        }

        [AllowAnonymous]
        public ActionResult SlideShow()
        {
            var list = db.Sliders.Where(m => m.Status != 0).ToList();
            return PartialView("_SlideShow", list);
        }

        [AllowAnonymous]
        public ActionResult ListPage()
        {
            var list = db.Posts.Where(m => m.Status == 1 && m.Type == "page")
                               .OrderByDescending(m => m.Created_At)
                               .ToList();
            return PartialView("_ListPage", list);
        }

        [AllowAnonymous]
        public ActionResult MainMenu()
        {
            var list = db.Menus.Where(m => m.Status == 1 && m.Position == "mainmenu").ToList();
            return PartialView("_MainMenu", list);
        }

        [AllowAnonymous]
        public ActionResult MainMenuWithCategory()
        {
            var listCat = db.Categorys.Where(m => m.Status == 1 && m.ParentId == 0);
            int[] arrayID = new int[] { 8, 19 };
            ViewBag.ListCatID = arrayID;
            return PartialView("_MainMenuWithCategory", listCat);
        }

        [AllowAnonymous]
        public ActionResult MainMenuWithSubCategory(int id)
        {
            var listCat = db.Categorys.Where(m => m.Status == 1 && m.ParentId == id);
            return PartialView("_MainMenuWithSubCategory", listCat);
        }

        [AllowAnonymous]
        public ActionResult MainMenuMobile()
        {
            var list = db.Menus.Where(m => m.Status == 1 && m.Type == "custom").ToList();
            return PartialView("_MainMenuMobile", list);
        }

        [AllowAnonymous]
        public ActionResult ListCate()
        {
            var list = db.Categorys.Where(m => m.Status != 0 && m.ParentId == 0).ToList();
            return PartialView("_ListCate", list);
        }

        [AllowAnonymous]
        public ActionResult Posts()
        {
            var list = db.Topics.Where(m => m.Status == 1 && m.ParentId == 0);
            return View("Posts", list); // Đây là trang riêng, nên giữ View()
        }

        [AllowAnonymous]
        public ActionResult PostHome(int topid)
        {
            List<int> listtopid = new List<int> { topid };
            var list2 = db.Topics.Where(m => m.ParentId == topid).Select(m => m.Id).ToList();
            listtopid.AddRange(list2);
            foreach (var id2 in list2)
            {
                var list3 = db.Topics.Where(m => m.ParentId == id2).Select(m => m.Id).ToList();
                listtopid.AddRange(list3);
            }

            var list = db.Posts.Where(m => m.Status == 1 && listtopid.Contains(m.Topid))
                               .OrderByDescending(m => m.Created_At)
                               .Take(6)
                               .ToList();

            return PartialView("_PostHome", list);
        }
        [AllowAnonymous]
        public ActionResult ListTopic()
        {
            var list = db.Topics.Where(m => m.Status != 0 && m.ParentId == 0).ToList();
            return View("ListTopic", list); // Trang riêng, giữ View()
        }

        [AllowAnonymous]
        public ActionResult PListPage()
        {
            var list = db.Posts.Where(m => m.Status == 1 && m.Type == "page");
            return View("PListPage", list); // Trang riêng, giữ View()
        }

        [AllowAnonymous]
        public ActionResult RecentlyViewedProducts()
        {
            var list = Session["RecentlyViewedProducts"];
            return PartialView("_RecentlyViewedProducts", list);
        }
    }
}
