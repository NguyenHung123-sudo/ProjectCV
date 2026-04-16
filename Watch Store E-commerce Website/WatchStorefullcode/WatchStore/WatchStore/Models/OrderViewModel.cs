using System;
using System.Collections.Generic;
using System.Linq;
using System.Web;

namespace WatchStore.Models
{
    public class OrderViewModel
    {
        public int OrderId { get; set; }
        public decimal Total { get; set; }
        public string QRCodeUrl { get; set; }
    }
}
