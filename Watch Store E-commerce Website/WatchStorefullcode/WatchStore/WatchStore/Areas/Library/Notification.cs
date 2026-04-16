using System;
using System.Collections.Generic;
using System.Linq;
using System.Web;

namespace WatchStore
{
    public class Notification
    {
        public static bool has_flash()
        {
            var noti = System.Web.HttpContext.Current.Session["Notification"] as ModelNotification;
            return noti != null;
        }

        public static void set_flash(string mgs, string mgs_type)
        {
            ModelNotification tb = new ModelNotification
            {
                mgs = mgs,
                mgs_type = mgs_type
            };

            System.Web.HttpContext.Current.Session["Notification"] = tb;
        }

        public static ModelNotification get_flash()
        {
            var noti = System.Web.HttpContext.Current.Session["Notification"] as ModelNotification;

            // Xóa khỏi session sau khi lấy
            System.Web.HttpContext.Current.Session.Remove("Notification");

            return noti;
        }
    }
}
