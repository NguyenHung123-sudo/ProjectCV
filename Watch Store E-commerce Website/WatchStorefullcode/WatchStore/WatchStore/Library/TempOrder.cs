using System.Collections.Generic;
using WatchStore.Library;

namespace WatchStore.Models
{
    public class TempOrder
    {
        public int UserId { get; set; }
        public string Address { get; set; }
        public string Email { get; set; }
        public string FullName { get; set; }
        public string Phone { get; set; }
        public string PaymentMethod { get; set; }
        public decimal Total { get; set; }
        public string Token { get; set; }
        public List<ModelCart> Cart { get; set; }
    }
}
