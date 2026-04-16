using System;
using System.Collections.Generic;
using System.Linq;
using System.Web;

namespace WatchStore.Library
{
    public class ModelCart
    {
        public int ProductID { get; set; }
        public string Name { get; set; }
        public string Slug { get; set; }
        public int Quantity { get; set; }
        public double Price { get; set; }
        public string Image { get; set; }

        // Gợi ý thêm nếu cần
        public double SubTotal => Quantity * Price; // Tự động tính
    }

}